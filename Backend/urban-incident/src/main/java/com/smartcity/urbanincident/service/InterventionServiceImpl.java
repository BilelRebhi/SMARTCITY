package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.InterventionResponse;
import com.smartcity.urbanincident.dto.ProgressRequest;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.Intervention;
import com.smartcity.urbanincident.entity.Notification;
import com.smartcity.urbanincident.entity.WorkOrder;
import com.smartcity.urbanincident.enums.DutyStatus;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.NotificationType;
import com.smartcity.urbanincident.enums.RecipientType;
import com.smartcity.urbanincident.enums.WorkOrderStatus;
import com.smartcity.urbanincident.exception.BusinessException;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.InterventionRepository;
import com.smartcity.urbanincident.repository.TechnicianRepository;
import com.smartcity.urbanincident.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class InterventionServiceImpl implements InterventionService {

    private final InterventionRepository interventionRepository;
    private final WorkOrderRepository workOrderRepository;
    private final IncidentRepository incidentRepository;
    private final TechnicianRepository technicianRepository;
    private final NotificationService notificationService;
    private final PushService pushService;

    @Override
    public InterventionResponse startIntervention(Long workOrderId) {
        WorkOrder order = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found with id: " + workOrderId));
        if (order.getTechnicianId() == null) {
            throw new BusinessException("Assign a technician to the work order before starting the intervention "
                    + "(PATCH /api/work-orders/{id}/assign?technicianId=...).");
        }
        if (interventionRepository.findByWorkOrderId(workOrderId).isPresent()) {
            throw new BusinessException("An intervention already exists for this work order.", HttpStatus.CONFLICT);
        }

        Intervention intervention = new Intervention();
        intervention.setWorkOrder(order);
        intervention.setTechnicianId(order.getTechnicianId());
        intervention.setStartDateTime(LocalDateTime.now());
        intervention.setWorkDate(LocalDate.now());
        intervention.setProgressPercent(0);
        Intervention saved = interventionRepository.save(intervention);
        // Keep the inverse side in sync for DTO mapping within the same transaction.
        order.setIntervention(saved);

        order.setStatus(WorkOrderStatus.IN_PROGRESS);
        workOrderRepository.save(order);

        setDutyStatus(order.getTechnicianId(), DutyStatus.BUSY); // on the way
        Incident incident = order.getIncident();
        if (incident != null) {
            incident.setStatus(IncidentStatus.IN_PROGRESS);
            incidentRepository.save(incident);
            notify(incident.getCitizenId(), RecipientType.CITIZEN,
                    "The technician is on the way for \"" + incident.getTitle() + "\".",
                    incident.getId());
            pushService.sendToCitizen(incident.getCitizenId(), "A technician is on the way",
                    incident.getTitle(), incident.getId());
        }
        return InterventionResponse.from(saved);
    }

    @Override
    public InterventionResponse updateProgress(Long interventionId, ProgressRequest request) {
        Intervention intervention = findIntervention(interventionId);
        if (intervention.getCompletedAt() != null) {
            throw new BusinessException("This intervention is already completed.");
        }
        if (request.getProgressPercent() != null && request.getProgressPercent() == 100) {
            return completeIntervention(interventionId, request);
        }
        if (request.getProgressPercent() != null) {
            intervention.setProgressPercent(request.getProgressPercent());
        }
        if (request.getWorkDescription() != null) {
            intervention.setWorkDescription(request.getWorkDescription());
        }
        if (request.getResult() != null) {
            intervention.setResult(request.getResult());
        }
        if (request.getResultPhotoUrls() != null && !request.getResultPhotoUrls().isEmpty()) {
            if (intervention.getResultPhotoUrls() == null) {
                intervention.setResultPhotoUrls(new ArrayList<>());
            }
            intervention.getResultPhotoUrls().addAll(request.getResultPhotoUrls());
        }
        Intervention savedProgress = interventionRepository.save(intervention);
        int pct = intervention.getProgressPercent() == null ? 0 : intervention.getProgressPercent();
        setDutyStatus(intervention.getTechnicianId(), pct >= 40 ? DutyStatus.ON_SITE : DutyStatus.BUSY);
        String desc = intervention.getWorkDescription() == null ? "" : intervention.getWorkDescription().toUpperCase();
        if (desc.contains("BLOCKED")) {
            WorkOrder wo = intervention.getWorkOrder();
            Incident inc = wo != null ? wo.getIncident() : null;
            notify(0L, RecipientType.ADMIN,
                    "Technician blocked on \"" + (inc != null ? inc.getTitle() : "intervention #" + interventionId)
                            + "\" — " + intervention.getWorkDescription(),
                    inc != null ? inc.getId() : null);
        }
        return InterventionResponse.from(savedProgress);
    }

    @Override
    public InterventionResponse completeIntervention(Long interventionId, ProgressRequest request) {
        Intervention intervention = findIntervention(interventionId);
        if (intervention.getCompletedAt() != null) {
            throw new BusinessException("This intervention is already completed.");
        }
        if (request.getResult() == null || request.getResult().isBlank()) {
            throw new BusinessException("A result is required to complete the intervention "
                    + "(record what was done: photo documentation, materials, validation).");
        }
        boolean hasAfterPhoto = (intervention.getResultPhotoUrls() != null && !intervention.getResultPhotoUrls().isEmpty())
                || (request.getResultPhotoUrls() != null && !request.getResultPhotoUrls().isEmpty());
        if (!hasAfterPhoto) {
            throw new BusinessException("An 'after' photo is required before completion "
                    + "(upload it beforehand, or send it in resultPhotoUrls). The citizen will compare before/after to verify.");
        }
        intervention.setProgressPercent(100);
        intervention.setResult(request.getResult());
        if (request.getWorkDescription() != null) {
            intervention.setWorkDescription(request.getWorkDescription());
        }
        if (request.getResultPhotoUrls() != null && !request.getResultPhotoUrls().isEmpty()) {
            if (intervention.getResultPhotoUrls() == null) {
                intervention.setResultPhotoUrls(new ArrayList<>());
            }
            intervention.getResultPhotoUrls().addAll(request.getResultPhotoUrls());
        }
        intervention.setCompletedAt(LocalDateTime.now());
        Intervention saved = interventionRepository.save(intervention);

        setDutyStatus(intervention.getTechnicianId(), DutyStatus.FREE);
        WorkOrder order = intervention.getWorkOrder();
        if (order != null) {
            order.setStatus(WorkOrderStatus.COMPLETED);
            workOrderRepository.save(order);
            Incident incident = order.getIncident();
            if (incident != null) {
                incident.setStatus(IncidentStatus.RESOLVED);
                incidentRepository.save(incident);
                notify(incident.getCitizenId(), RecipientType.CITIZEN,
                        "Repair finished for \"" + incident.getTitle() + "\". Result: " + saved.getResult()
                                + " - please verify: is it really fixed?",
                        incident.getId());
                pushService.sendToCitizen(incident.getCitizenId(), "Is it working again?",
                        "Please verify the repair for \"" + incident.getTitle() + "\"", incident.getId());
            }
            // Grouped neighbours are fixed by the same visit.
            if (order.getLinkedIncidentIds() != null) {
                for (Long linkedId : order.getLinkedIncidentIds()) {
                    incidentRepository.findById(linkedId).ifPresent(linked -> {
                        if (linked.getStatus() == IncidentStatus.ASSIGNED || linked.getStatus() == IncidentStatus.IN_PROGRESS) {
                            linked.setStatus(IncidentStatus.RESOLVED);
                            incidentRepository.save(linked);
                            notify(linked.getCitizenId(), RecipientType.CITIZEN,
                                    "Repair finished for \"" + linked.getTitle() + "\" (grouped visit) - please verify: is it really fixed?",
                                    linked.getId());
                        }
                    });
                }
            }
        }
        return InterventionResponse.from(saved);
    }

    @Override
    public InterventionResponse addResultPhotos(Long interventionId, List<String> photoUrls) {
        Intervention intervention = findIntervention(interventionId);
        if (intervention.getResultPhotoUrls() == null) {
            intervention.setResultPhotoUrls(new ArrayList<>());
        }
        intervention.getResultPhotoUrls().addAll(photoUrls);
        return InterventionResponse.from(interventionRepository.save(intervention));
    }

    @Override
    @Transactional(readOnly = true)
    public InterventionResponse getInterventionById(Long id) {
        return InterventionResponse.from(findIntervention(id));
    }

    @Override
    @Transactional(readOnly = true)
    public InterventionResponse getInterventionByWorkOrder(Long workOrderId) {
        return interventionRepository.findByWorkOrderId(workOrderId)
                .map(InterventionResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("No intervention found for work order id: " + workOrderId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterventionResponse> getInterventionsByTechnician(Long technicianId) {
        return interventionRepository.findByTechnicianId(technicianId).stream().map(InterventionResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterventionResponse> getAllInterventions() {
        return interventionRepository.findAll().stream().map(InterventionResponse::from).toList();
    }

    @Override
    public void deleteIntervention(Long id) {
        if (!interventionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Intervention not found with id: " + id);
        }
        interventionRepository.deleteById(id);
    }

    private Intervention findIntervention(Long id) {
        return interventionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Intervention not found with id: " + id));
    }

    private void notify(Long recipientId, RecipientType type, String message, Long incidentId) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId == null ? 0L : recipientId);
        notification.setRecipientType(type);
        notification.setMessage(message);
        notification.setNotificationType(NotificationType.IN_APP);
        notification.setIsRead(false);
        notification.setIncidentId(incidentId);
        notificationService.createNotification(notification);
    }

    private void setDutyStatus(Long technicianId, DutyStatus status) {
        if (technicianId == null) return;
        technicianRepository.findById(technicianId).ifPresent(t -> {
            t.setDutyStatus(status);
            technicianRepository.save(t);
        });
    }
}
