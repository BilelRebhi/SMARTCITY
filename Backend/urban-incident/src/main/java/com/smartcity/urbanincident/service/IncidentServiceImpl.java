package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.client.MobilityClient;
import com.smartcity.urbanincident.dto.DashboardStats;
import com.smartcity.urbanincident.dto.IncidentRequest;
import com.smartcity.urbanincident.dto.IncidentResponse;
import com.smartcity.urbanincident.dto.ReviewRequest;
import com.smartcity.urbanincident.dto.TimelineEvent;
import com.smartcity.urbanincident.dto.TrafficConditionDTO;
import com.smartcity.urbanincident.dto.TrafficUpdateRequest;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.Notification;
import com.smartcity.urbanincident.entity.ResolutionConfirmation;
import com.smartcity.urbanincident.entity.WorkOrder;
import com.smartcity.urbanincident.enums.IncidentCategory;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.NotificationType;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.enums.RecipientType;
import com.smartcity.urbanincident.exception.BusinessException;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.producer.IncidentProducer;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.ResolutionConfirmationRepository;
import com.smartcity.urbanincident.repository.TechnicianRepository;
import com.smartcity.urbanincident.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class IncidentServiceImpl implements IncidentService {

    private final IncidentRepository incidentRepository;
    private final WorkOrderRepository workOrderRepository;
    private final ResolutionConfirmationRepository confirmationRepository;
    private final TechnicianRepository technicianRepository;
    private final NotificationService notificationService;
    private final MobilityClient mobilityClient;
    private final IncidentProducer incidentProducer;

    @Override
    public Incident createIncident(Incident incident) {
        return reportEntity(incident);
    }

    @Override
    public IncidentResponse reportIncident(IncidentRequest request) {
        Incident incident = new Incident();
        incident.setTitle(request.getTitle());
        incident.setDescription(request.getDescription());
        incident.setCategory(request.getCategory() == null ? IncidentCategory.OTHER : request.getCategory());
        incident.setLatitude(request.getLatitude());
        incident.setLongitude(request.getLongitude());
        incident.setAddress(request.getAddress());
        incident.setCitizenId(request.getCitizenId());
        incident.setCitizenName(request.getCitizenName());
        incident.setPhotoUrls(request.getPhotoUrls() == null ? new ArrayList<>() : request.getPhotoUrls());
        incident.setStatus(IncidentStatus.REPORTED);
        return IncidentResponse.from(reportEntity(incident));
    }

    private Incident reportEntity(Incident incident) {
        if (incident.getLatitude() == null || incident.getLongitude() == null) {
            throw new BusinessException("Pin a location (latitude and longitude) before reporting.");
        }
        if (incident.getStatus() == null) {
            incident.setStatus(IncidentStatus.REPORTED);
        }
        Incident saved = incidentRepository.save(incident);
        notifyQuietly(String.format("New incident reported: %s (id=%s)", saved.getTitle(), saved.getId()));
        notificationService.createNotification(buildNotification(
                saved.getCitizenId(),
                RecipientType.CITIZEN,
                "Your report \"" + saved.getTitle() + "\" was received. Tracking status: REPORTED."
        ));
        notifyMobilityIfTrafficRelated(saved);
        return saved;
    }

    @Override
    public IncidentResponse addPhotos(Long id, List<String> photoUrls) {
        Incident incident = findIncident(id);
        if (incident.getPhotoUrls() == null) {
            incident.setPhotoUrls(new ArrayList<>());
        }
        incident.getPhotoUrls().addAll(photoUrls);
        return IncidentResponse.from(incidentRepository.save(incident));
    }

    @Override
    public IncidentResponse reviewIncident(Long id, ReviewRequest request) {
        Incident incident = findIncident(id);
        if (incident.getStatus() != IncidentStatus.REPORTED && incident.getStatus() != IncidentStatus.UNDER_REVIEW) {
            throw new BusinessException("Only reported incidents can be reviewed. Current status: " + incident.getStatus());
        }
        String decision = request.getDecision().trim().toUpperCase(Locale.ROOT);
        incident.setCategory(request.getCategory());
        incident.setPriority(request.getPriority() == null ? Priority.MEDIUM : request.getPriority());
        incident.setSeverity(request.getSeverity());
        incident.setReviewedBy(request.getReviewedBy() == null ? "Municipal Agent" : request.getReviewedBy());
        incident.setReviewedAt(LocalDateTime.now());

        if ("ACCEPT".equals(decision) || "ACCEPTED".equals(decision)) {
            incident.setStatus(IncidentStatus.ACCEPTED);
            incident.setRejectionReason(null);
            notificationService.createNotification(buildNotification(
                    incident.getCitizenId(),
                    RecipientType.CITIZEN,
                    "Good news: your incident \"" + incident.getTitle() + "\" was accepted. Priority: " + incident.getPriority()
            ));
            notifyQuietly("Incident " + id + " accepted with priority " + incident.getPriority());
        } else if ("REJECT".equals(decision) || "REJECTED".equals(decision)) {
            if (request.getRejectionReason() == null || request.getRejectionReason().isBlank()) {
                throw new BusinessException("A rejection reason is required.");
            }
            incident.setStatus(IncidentStatus.REJECTED);
            incident.setRejectionReason(request.getRejectionReason());
            notificationService.createNotification(buildNotification(
                    incident.getCitizenId(),
                    RecipientType.CITIZEN,
                    "Your incident \"" + incident.getTitle() + "\" was rejected: " + request.getRejectionReason()
            ));
            notifyQuietly("Incident " + id + " rejected");
        } else {
            throw new BusinessException("Decision must be ACCEPT or REJECT.");
        }
        return IncidentResponse.from(incidentRepository.save(incident));
    }

    @Override
    public Incident updateIncident(Long id, Incident incident) {
        Incident existing = findIncident(id);
        existing.setTitle(incident.getTitle());
        existing.setDescription(incident.getDescription());
        existing.setCategory(incident.getCategory());
        existing.setLatitude(incident.getLatitude());
        existing.setLongitude(incident.getLongitude());
        existing.setAddress(incident.getAddress());
        if (incident.getPhotoUrls() != null) {
            existing.setPhotoUrls(incident.getPhotoUrls());
        }
        return incidentRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Incident> getIncidentById(Long id) {
        return incidentRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public IncidentResponse getIncidentResponse(Long id) {
        return IncidentResponse.from(findIncident(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Incident> getAllIncidents() {
        return incidentRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> getAllIncidentResponses() {
        return incidentRepository.findAll().stream().map(IncidentResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Incident> getIncidentsByCitizen(Long citizenId) {
        return incidentRepository.findByCitizenId(citizenId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> getIncidentResponsesByCitizen(Long citizenId) {
        return incidentRepository.findByCitizenId(citizenId).stream()
                .sorted(Comparator.comparing(Incident::getCreatedAt).reversed())
                .map(IncidentResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Incident> getIncidentsByStatus(IncidentStatus status) {
        return incidentRepository.findByStatus(status);
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> getIncidentResponsesByStatus(IncidentStatus status) {
        return incidentRepository.findByStatus(status).stream().map(IncidentResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> getAgentQueue() {
        return incidentRepository.findByStatusIn(List.of(IncidentStatus.REPORTED, IncidentStatus.UNDER_REVIEW))
                .stream()
                .sorted(Comparator.comparing(Incident::getCreatedAt))
                .map(IncidentResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> getAdminQueue() {
        return incidentRepository.findByStatusIn(List.of(IncidentStatus.ACCEPTED, IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS))
                .stream()
                .sorted(Comparator.comparing(Incident::getPriority, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(IncidentResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimelineEvent> getTimeline(Long incidentId) {
        Incident incident = findIncident(id(incidentId));
        List<TimelineEvent> events = new ArrayList<>();
        events.add(new TimelineEvent("CITIZEN", "Reported incident", incident.getTitle(), incident.getCreatedAt()));
        if (incident.getReviewedAt() != null) {
            String detail = incident.getStatus() == IncidentStatus.REJECTED
                    ? "Rejected: " + incident.getRejectionReason()
                    : "Accepted - category " + incident.getCategory() + " - priority " + incident.getPriority();
            events.add(new TimelineEvent("MUNICIPALITY AGENT", "Review & validate", detail, incident.getReviewedAt()));
        }
        List<WorkOrder> orders = workOrderRepository.findByIncidentId(incidentId);
        for (WorkOrder order : orders) {
            events.add(new TimelineEvent(
                    "MUNICIPALITY RESPONSIBLE",
                    "Work order created",
                    order.getTitle() + (order.getTechnicianId() != null ? " - technician #" + order.getTechnicianId() : ""),
                    incident.getUpdatedAt()
            ));
            if (order.getIntervention() != null) {
                events.add(new TimelineEvent(
                        "TECHNICIAN",
                        "Intervention started",
                        order.getIntervention().getWorkDescription(),
                        order.getIntervention().getStartDateTime()
                ));
                if (order.getIntervention().getCompletedAt() != null) {
                    events.add(new TimelineEvent(
                            "TECHNICIAN",
                            "Result recorded",
                            order.getIntervention().getResult(),
                            order.getIntervention().getCompletedAt()
                    ));
                }
            }
        }
        confirmationRepository.findByIncidentId(incidentId).ifPresent(conf ->
                events.add(new TimelineEvent(
                        "RESOLUTION",
                        Boolean.TRUE.equals(conf.getIsResolved()) ? "Resolution verified" : "Resolution disputed",
                        conf.getFeedback(),
                        conf.getConfirmationDate()
                )));
        events.sort(Comparator.comparing(TimelineEvent::getAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return events;
    }

    private Long id(Long incidentId) {
        return incidentId;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardStats getDashboardStats() {
        return DashboardStats.builder()
                .totalIncidents(incidentRepository.count())
                .reported(incidentRepository.countByStatus(IncidentStatus.REPORTED))
                .accepted(incidentRepository.countByStatus(IncidentStatus.ACCEPTED))
                .inProgress(incidentRepository.countByStatus(IncidentStatus.IN_PROGRESS))
                .resolved(incidentRepository.countByStatus(IncidentStatus.RESOLVED)
                        + incidentRepository.countByStatus(IncidentStatus.VERIFIED)
                        + incidentRepository.countByStatus(IncidentStatus.CLOSED))
                .rejected(incidentRepository.countByStatus(IncidentStatus.REJECTED))
                .openWorkOrders(workOrderRepository.findAll().stream()
                        .filter(w -> w.getStatus() != com.smartcity.urbanincident.enums.WorkOrderStatus.COMPLETED
                                && w.getStatus() != com.smartcity.urbanincident.enums.WorkOrderStatus.CANCELLED)
                        .count())
                .techniciansAvailable(technicianRepository.findAll().stream().filter(t -> t.isAvailable()).count())
                .build();
    }

    @Override
    public void deleteIncident(Long id) {
        if (!incidentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Incident not found with id: " + id);
        }
        incidentRepository.deleteById(id);
    }

    @Override
    public Incident updateIncidentStatus(Long id, IncidentStatus status) {
        Incident incident = findIncident(id);
        incident.setStatus(status);
        Incident saved = incidentRepository.save(incident);
        notifyQuietly("Incident " + saved.getId() + " status -> " + saved.getStatus());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrafficConditionDTO> getTrafficConditions() {
        try {
            return mobilityClient.getTrafficConditions();
        } catch (Exception ex) {
            log.warn("Smart Mobility unavailable: {}", ex.getMessage());
            return Collections.emptyList();
        }
    }

    private Incident findIncident(Long id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + id));
    }

    private void notifyMobilityIfTrafficRelated(Incident incident) {
        if (incident.getCategory() != IncidentCategory.TRAFFIC
                && incident.getCategory() != IncidentCategory.ROAD_DAMAGE) {
            return;
        }
        try {
            TrafficUpdateRequest update = new TrafficUpdateRequest(
                    incident.getId(),
                    incident.getTitle(),
                    incident.getLatitude(),
                    incident.getLongitude(),
                    "BLOCKED"
            );
            mobilityClient.notifyIncidentImpact(update);
        } catch (Exception ex) {
            log.warn("Traffic notification skipped: {}", ex.getMessage());
        }
    }

    private void notifyQuietly(String message) {
        try {
            incidentProducer.sendIncidentNotification(message);
        } catch (Exception ex) {
            log.warn("RabbitMQ notification skipped: {}", ex.getMessage());
        }
    }

    private Notification buildNotification(Long recipientId, RecipientType type, String message) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId == null ? 0L : recipientId);
        notification.setRecipientType(type);
        notification.setMessage(message);
        notification.setNotificationType(NotificationType.IN_APP);
        notification.setIsRead(false);
        return notification;
    }
}
