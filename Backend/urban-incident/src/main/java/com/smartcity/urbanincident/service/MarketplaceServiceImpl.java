package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.MarketplaceRequests;
import com.smartcity.urbanincident.entity.*;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.enums.WorkOrderStatus;
import com.smartcity.urbanincident.exception.BusinessException;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Urban Maintenance Marketplace.
 * Explains its scoring: price 35 %, speed 30 %, rating 20 %, certification 15 %.
 * Awarding attaches the chosen company to the EXISTING work-order flow.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MarketplaceServiceImpl implements MarketplaceService {

    private final ServiceRequestRepository serviceRequestRepository;
    private final CompanyProposalRepository proposalRepository;
    private final MaintenanceCompanyRepository companyRepository;
    private final IncidentRepository incidentRepository;
    private final WorkOrderRepository workOrderRepository;
    private final PushService pushService;

    @Override
    @Transactional(readOnly = true)
    public List<MaintenanceCompany> listCompanies() {
        return companyRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaintenanceCompany> listBySpecialty(String specialty) {
        if (specialty == null || specialty.isBlank()) return listCompanies();
        return companyRepository.findAll().stream()
                .filter(c -> specialty.equalsIgnoreCase(c.getSpecialty()))
                .toList();
    }

    @Override
    public ServiceRequest publish(MarketplaceRequests.CreateServiceRequest request) {
        ServiceRequest sr = new ServiceRequest();
        sr.setTitle(request.getTitle());
        sr.setIncidentId(request.getIncidentId());
        sr.setSpecialty(request.getSpecialty().trim().toUpperCase());
        sr.setPriority(request.getPriority() == null ? "HIGH" : request.getPriority().trim().toUpperCase());
        sr.setLocation(request.getLocation());
        sr.setExpectedIntervention(request.getExpectedIntervention());
        sr.setMaxBudget(request.getMaxBudget());
        sr.setStatus("PUBLISHED");
        if (request.getSubmissionDeadline() != null && !request.getSubmissionDeadline().isBlank()) {
            try {
                sr.setSubmissionDeadline(LocalDateTime.parse(request.getSubmissionDeadline().trim()));
            } catch (Exception ignored) {
                // keep null
            }
        }
        return serviceRequestRepository.save(sr);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceRequest> listRequests(String status) {
        if (status == null || status.isBlank()) return serviceRequestRepository.findAllByOrderByCreatedAtDesc();
        return serviceRequestRepository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase());
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceRequest getRequest(Long id) {
        return serviceRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found with id: " + id));
    }

    @Override
    public CompanyProposal submitProposal(Long serviceRequestId, MarketplaceRequests.CreateProposal request) {
        ServiceRequest sr = getRequest(serviceRequestId);
        if (!List.of("PUBLISHED", "PROPOSAL_RECEIVED").contains(sr.getStatus())) {
            throw new BusinessException("This request no longer accepts proposals (status: " + sr.getStatus() + ").");
        }
        MaintenanceCompany company = companyRepository.findByCode(request.getCompanyCode())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with code: " + request.getCompanyCode()));
        if (!"APPROVED".equals(company.getStatus())) {
            throw new BusinessException("Company " + company.getCode() + " is not approved to bid.");
        }

        CompanyProposal proposal = new CompanyProposal();
        proposal.setServiceRequestId(serviceRequestId);
        proposal.setCompanyId(company.getId());
        proposal.setEstimatedPrice(request.getEstimatedPrice());
        proposal.setEstimatedDays(request.getEstimatedDays());
        proposal.setTeamSize(request.getTeamSize() == null ? company.getTeamSize() : request.getTeamSize());
        proposal.setMethod(request.getMethod());
        proposal.setCertified(request.getCertified() == null || request.getCertified());
        proposal.setDocuments(request.getDocuments());
        proposal.setStatus("SUBMITTED");
        CompanyProposal saved = proposalRepository.save(proposal);

        if ("PUBLISHED".equals(sr.getStatus())) {
            sr.setStatus("PROPOSAL_RECEIVED");
            serviceRequestRepository.save(sr);
        }
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyProposal> listProposals(Long serviceRequestId) {
        return proposalRepository.findByServiceRequestId(serviceRequestId);
    }

    @Override
    public List<CompanyProposal> compareProposals(Long serviceRequestId) {
        getRequest(serviceRequestId);
        List<CompanyProposal> proposals = proposalRepository.findByServiceRequestId(serviceRequestId);
        for (CompanyProposal p : proposals) {
            p.setEvaluationScore(scoreProposal(p, proposals));
            proposalRepository.save(p);
        }
        proposals.sort(Comparator.comparingInt((CompanyProposal p) -> p.getEvaluationScore() == null ? 0 : p.getEvaluationScore()).reversed());
        return proposals;
    }

    private int scoreProposal(CompanyProposal p, List<CompanyProposal> all) {
        int score = 0;
        // Price 35 %
        java.math.BigDecimal minPrice = all.stream().map(CompanyProposal::getEstimatedPrice)
                .filter(v -> v != null).min(java.math.BigDecimal::compareTo).orElse(null);
        if (minPrice != null && p.getEstimatedPrice() != null && minPrice.signum() > 0) {
            double ratio = minPrice.doubleValue() / p.getEstimatedPrice().doubleValue();
            score += (int) Math.round(35 * ratio);
        }
        // Speed 30 %
        Integer minDays = all.stream().map(CompanyProposal::getEstimatedDays).filter(v -> v != null)
                .min(Integer::compareTo).orElse(null);
        if (minDays != null && p.getEstimatedDays() != null && minDays > 0) {
            score += (int) Math.round(30.0 * minDays / p.getEstimatedDays());
        }
        // Rating 20 %
        companyRepository.findById(p.getCompanyId()).ifPresent(company -> {
            // store rating-based points via reflection-free scale: rating/5 * 20
            // (kept in a local through the score extension below)
        });
        double rating = companyRepository.findById(p.getCompanyId()).map(MaintenanceCompany::getRating).orElse(0.0);
        score += (int) Math.round(20 * Math.min(1.0, rating / 5.0));
        // Certification 15 %
        if (p.isCertified()) score += 15;
        return Math.max(0, Math.min(100, score));
    }

    @Override
    public Map<String, Object> award(Long serviceRequestId, Long proposalId) {
        ServiceRequest sr = getRequest(serviceRequestId);
        CompanyProposal winner = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposal not found with id: " + proposalId));
        if (!winner.getServiceRequestId().equals(serviceRequestId)) {
            throw new BusinessException("Proposal does not belong to this service request.");
        }
        MaintenanceCompany company = companyRepository.findById(winner.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + winner.getCompanyId()));

        winner.setStatus("ACCEPTED");
        proposalRepository.save(winner);
        for (CompanyProposal other : proposalRepository.findByServiceRequestId(serviceRequestId)) {
            if (!other.getId().equals(winner.getId()) && "SUBMITTED".equals(other.getStatus())) {
                other.setStatus("REJECTED");
                proposalRepository.save(other);
            }
        }
        sr.setStatus("AWARDED");
        serviceRequestRepository.save(sr);

        Long workOrderId = null;
        if (sr.getIncidentId() != null) {
            Incident incident = incidentRepository.findById(sr.getIncidentId()).orElse(null);
            if (incident != null) {
                boolean hasActive = workOrderRepository.findByIncidentId(incident.getId()).stream()
                        .anyMatch(w -> w.getStatus() != WorkOrderStatus.CANCELLED && w.getStatus() != WorkOrderStatus.COMPLETED);
                if (!hasActive) {
                    WorkOrder order = new WorkOrder();
                    order.setIncident(incident);
                    order.setTitle("External: " + sr.getTitle() + " (" + company.getName() + ")");
                    order.setDescription(sr.getExpectedIntervention());
                    order.setPriority(parsePriority(sr.getPriority()));
                    order.setStatus(WorkOrderStatus.ASSIGNED);
                    order.setTechnicianId(null); // external team, tracked via the marketplace
                    order.setEstimatedDuration(winner.getEstimatedDays() == null ? null : winner.getEstimatedDays() * 480);
                    workOrderId = workOrderRepository.save(order).getId();
                }
                if (incident.getStatus() == IncidentStatus.ACCEPTED) {
                    incident.setStatus(IncidentStatus.ASSIGNED);
                    incidentRepository.save(incident);
                }
            }
        }

        // Notify the company contact channel (push to admins/citizen-linked incident as well).
        pushService.sendToAdmins("External company awarded",
                company.getName() + " won \"" + sr.getTitle() + "\"", sr.getIncidentId());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("serviceRequestId", sr.getId());
        out.put("proposalId", winner.getId());
        out.put("companyCode", company.getCode());
        out.put("companyName", company.getName());
        out.put("workOrderId", workOrderId);
        out.put("status", sr.getStatus());
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyProposal> myProposals(String companyCode) {
        MaintenanceCompany company = companyRepository.findByCode(companyCode)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with code: " + companyCode));
        return proposalRepository.findByCompanyId(company.getId());
    }

    private Priority parsePriority(String raw) {
        try {
            return Priority.valueOf(raw == null ? "HIGH" : raw.trim().toUpperCase());
        } catch (Exception ex) {
            return Priority.HIGH;
        }
    }
}
