package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.DelayRequest;
import com.smartcity.urbanincident.dto.ScheduleRequest;
import com.smartcity.urbanincident.dto.WorkOrderRequest;
import com.smartcity.urbanincident.dto.WorkOrderResponse;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.Notification;
import com.smartcity.urbanincident.entity.Technician;
import com.smartcity.urbanincident.entity.WorkOrder;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.NotificationType;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.enums.RecipientType;
import com.smartcity.urbanincident.enums.WorkOrderStatus;
import com.smartcity.urbanincident.exception.BusinessException;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.TechnicianRepository;
import com.smartcity.urbanincident.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class WorkOrderServiceImpl implements WorkOrderService {

    private final WorkOrderRepository workOrderRepository;
    private final IncidentRepository incidentRepository;
    private final TechnicianRepository technicianRepository;
    private final NotificationService notificationService;
    private final PushService pushService;

    @Override
    public WorkOrderResponse createWorkOrder(WorkOrderRequest request) {
        Incident incident = incidentRepository.findById(request.getIncidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + request.getIncidentId()));

        // Business rule (photo): one work order per task/incident.
        boolean alreadyHasActive = workOrderRepository.findByIncidentId(incident.getId()).stream()
                .anyMatch(w -> w.getStatus() != WorkOrderStatus.CANCELLED && w.getStatus() != WorkOrderStatus.COMPLETED);
        if (alreadyHasActive) {
            throw new BusinessException("This incident already has a work order (one work order per incident).",
                    HttpStatus.CONFLICT);
        }
        // Business rule: only an accepted (or reopened, for a follow-up repair) incident can be organized.
        if (incident.getStatus() != IncidentStatus.ACCEPTED && incident.getStatus() != IncidentStatus.REOPENED) {
            throw new BusinessException("A work order can only be created for an ACCEPTED or REOPENED incident. "
                    + "Current status: " + incident.getStatus() + ". Ask the municipality agent to review it first.");
        }

        WorkOrder order = new WorkOrder();
        order.setIncident(incident);
        order.setTitle(request.getTitle());
        order.setDescription(request.getDescription());
        order.setPriority(request.getPriority() != null ? request.getPriority()
                : incident.getPriority() != null ? incident.getPriority() : Priority.MEDIUM);
        order.setPlannedDate(request.getPlannedDate());
        order.setStartTime(request.getStartTime());
        order.setEstimatedDuration(request.getEstimatedDuration());
        order.setStatus(WorkOrderStatus.PENDING);

        // Group nearby incidents into the same visit (one trip, several repairs).
        List<Incident> linkedIncidents = new java.util.ArrayList<>();
        if (request.getAdditionalIncidentIds() != null) {
            for (Long linkedId : request.getAdditionalIncidentIds()) {
                if (linkedId.equals(incident.getId())) continue;
                Incident linked = incidentRepository.findById(linkedId)
                        .orElseThrow(() -> new ResourceNotFoundException("Linked incident not found with id: " + linkedId));
                if (linked.getStatus() != IncidentStatus.ACCEPTED && linked.getStatus() != IncidentStatus.REOPENED) {
                    throw new BusinessException("Linked incident #" + linkedId + " is not ACCEPTED/REOPENED (status: " + linked.getStatus() + ").");
                }
                boolean linkedHasActive = workOrderRepository.findByIncidentId(linked.getId()).stream()
                        .anyMatch(w -> w.getStatus() != WorkOrderStatus.CANCELLED && w.getStatus() != WorkOrderStatus.COMPLETED);
                if (linkedHasActive) {
                    throw new BusinessException("Linked incident #" + linkedId + " already has an active work order (one work order per incident).",
                            HttpStatus.CONFLICT);
                }
                linkedIncidents.add(linked);
                order.getLinkedIncidentIds().add(linked.getId());
            }
        }

        if (request.getTechnicianId() != null) {
            Technician technician = findTechnician(request.getTechnicianId());
            validateTechnicianSchedule(technician.getId(), request.getPlannedDate(), request.getStartTime(),
                    request.getEstimatedDuration(), null);
            order.setTechnicianId(technician.getId());
            order.setStatus(WorkOrderStatus.ASSIGNED);
            incident.setStatus(IncidentStatus.ASSIGNED);
            incidentRepository.save(incident);
            for (Incident linked : linkedIncidents) {
                linked.setStatus(IncidentStatus.ASSIGNED);
                incidentRepository.save(linked);
            }
            notify(technician.getId(), RecipientType.TECHNICIAN,
                    "New intervention assigned: \"" + order.getTitle() + "\" - " + incident.getTitle()
                            + (linkedIncidents.isEmpty() ? "" : " (+" + linkedIncidents.size() + " nearby incident(s) grouped)"),
                    incident.getId());
            pushService.sendToTechnician(technician.getId(),
                    "New job: " + order.getTitle(),
                    incident.getAddress() != null ? incident.getAddress() : incident.getTitle(),
                    incident.getId());
        }
        WorkOrder saved = workOrderRepository.save(order);
        // Keep the inverse side in sync for DTO mapping within the same transaction.
        if (incident.getWorkOrders() != null) {
            incident.getWorkOrders().add(saved);
        }
        notify(incident.getCitizenId(), RecipientType.CITIZEN,
                "Your incident \"" + incident.getTitle() + "\" is being organized: work order \"" + saved.getTitle() + "\" created.",
                incident.getId());
        return WorkOrderResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkOrderResponse getWorkOrderById(Long id) {
        return WorkOrderResponse.from(findWorkOrder(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkOrderResponse> getAllWorkOrders() {
        return workOrderRepository.findAll().stream().map(WorkOrderResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkOrderResponse> getWorkOrdersByIncident(Long incidentId) {
        return workOrderRepository.findByIncidentId(incidentId).stream().map(WorkOrderResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkOrderResponse> getWorkOrdersByTechnician(Long technicianId) {
        return workOrderRepository.findByTechnicianId(technicianId).stream().map(WorkOrderResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkOrderResponse> getWorkOrdersByStatus(WorkOrderStatus status) {
        return workOrderRepository.findByStatus(status).stream().map(WorkOrderResponse::from).toList();
    }

    @Override
    public WorkOrderResponse assignTechnician(Long workOrderId, Long technicianId) {
        WorkOrder order = findWorkOrder(workOrderId);
        if (order.getStatus() == WorkOrderStatus.COMPLETED || order.getStatus() == WorkOrderStatus.CANCELLED
                || order.getStatus() == WorkOrderStatus.IN_PROGRESS) {
            throw new BusinessException("Technician cannot be changed while the work order is " + order.getStatus());
        }
        Technician technician = findTechnician(technicianId);
        validateTechnicianSchedule(technician.getId(), order.getPlannedDate(), order.getStartTime(),
                order.getEstimatedDuration(), order.getId());
        order.setTechnicianId(technician.getId());
        order.setStatus(WorkOrderStatus.ASSIGNED);
        WorkOrder saved = workOrderRepository.save(order);

        Incident incident = order.getIncident();
        if (incident != null && (incident.getStatus() == IncidentStatus.ACCEPTED || incident.getStatus() == IncidentStatus.REOPENED)) {
            incident.setStatus(IncidentStatus.ASSIGNED);
            incidentRepository.save(incident);
            if (order.getLinkedIncidentIds() != null) {
                for (Long linkedId : order.getLinkedIncidentIds()) {
                    incidentRepository.findById(linkedId).ifPresent(linked -> {
                        linked.setStatus(IncidentStatus.ASSIGNED);
                        incidentRepository.save(linked);
                    });
                }
            }
        }
        notify(technician.getId(), RecipientType.TECHNICIAN,
                "You were assigned to work order \"" + saved.getTitle() + "\""
                        + (saved.getPlannedDate() != null ? " planned on " + saved.getPlannedDate() : "") + ".",
                incident != null ? incident.getId() : null);
        return WorkOrderResponse.from(saved);
    }

    @Override
    public WorkOrderResponse scheduleWorkOrder(Long workOrderId, ScheduleRequest request) {
        WorkOrder order = findWorkOrder(workOrderId);
        java.time.LocalDate newDate = request.getPlannedDate() != null ? request.getPlannedDate() : order.getPlannedDate();
        java.time.LocalTime newTime = request.getStartTime() != null ? request.getStartTime() : order.getStartTime();
        Integer newDuration = request.getEstimatedDuration() != null ? request.getEstimatedDuration() : order.getEstimatedDuration();
        if (order.getTechnicianId() != null) {
            validateTechnicianSchedule(order.getTechnicianId(), newDate, newTime, newDuration, order.getId());
        }
        order.setPlannedDate(newDate);
        order.setStartTime(newTime);
        order.setEstimatedDuration(newDuration);
        WorkOrder savedScheduled = workOrderRepository.save(order);
        Incident scheduledIncident = order.getIncident();
        if (scheduledIncident != null && newDate != null) {
            pushService.sendToCitizen(scheduledIncident.getCitizenId(),
                    "Your repair is scheduled",
                    "Visit planned on " + newDate + (newTime != null ? " at " + newTime : ""),
                    scheduledIncident.getId());
        }
        return WorkOrderResponse.from(savedScheduled);
    }

    /** Blocks overlapping bookings for the same technician on the same day (409 Conflict). */
    private void validateTechnicianSchedule(Long technicianId, java.time.LocalDate date, java.time.LocalTime startTime,
                                            Integer durationMinutes, Long excludeWorkOrderId) {
        if (technicianId == null || date == null) return;
        java.time.LocalTime start = startTime != null ? startTime : java.time.LocalTime.of(8, 0);
        int duration = durationMinutes != null && durationMinutes > 0 ? durationMinutes : 60;
        java.time.LocalTime end = start.plusMinutes(duration);
        for (WorkOrder other : workOrderRepository.findByTechnicianId(technicianId)) {
            if (excludeWorkOrderId != null && excludeWorkOrderId.equals(other.getId())) continue;
            if (other.getStatus() == WorkOrderStatus.CANCELLED || other.getStatus() == WorkOrderStatus.COMPLETED) continue;
            if (!date.equals(other.getPlannedDate())) continue;
            java.time.LocalTime otherStart = other.getStartTime() != null ? other.getStartTime() : java.time.LocalTime.of(8, 0);
            int otherDuration = other.getEstimatedDuration() != null && other.getEstimatedDuration() > 0 ? other.getEstimatedDuration() : 60;
            java.time.LocalTime otherEnd = otherStart.plusMinutes(otherDuration);
            if (start.isBefore(otherEnd) && otherStart.isBefore(end)) {
                throw new BusinessException("Technician #" + technicianId + " is already booked on " + date
                        + " from " + otherStart + " to " + otherEnd + " (work order #" + other.getId()
                        + ") — overlapping bookings are blocked.", HttpStatus.CONFLICT);
            }
        }
    }

    @Override
    public WorkOrderResponse delayWorkOrder(Long workOrderId, DelayRequest request) {
        WorkOrder order = findWorkOrder(workOrderId);
        if (order.getStatus() == WorkOrderStatus.COMPLETED || order.getStatus() == WorkOrderStatus.CANCELLED) {
            throw new BusinessException("A completed/cancelled work order cannot be delayed.");
        }
        order.setPlannedDate(request.getNewPlannedDate());
        WorkOrder saved = workOrderRepository.save(order);

        Incident incident = order.getIncident();
        if (incident != null) {
            // The promise to the citizen moves transparently; SLA watch restarts from the new date.
            java.time.LocalDateTime newDeadline = request.getNewPlannedDate().atTime(23, 59);
            if (incident.getDeadlineAt() == null || newDeadline.isAfter(incident.getDeadlineAt())) {
                incident.setDeadlineAt(newDeadline);
            }
            incident.setSla10hNotified(false);
            incident.setSlaOverdueNotified(false);
            incidentRepository.save(incident);
            notify(incident.getCitizenId(), RecipientType.CITIZEN,
                    "Honest update on \"" + incident.getTitle() + "\": the repair is delayed (" + request.getReason()
                            + "). New planned date: " + request.getNewPlannedDate() + ". Sorry for the wait — we will keep you posted.",
                    incident.getId());
        }
        pushService.sendToCitizen(incident != null ? incident.getCitizenId() : null,
                "Repair delayed",
                "New planned date: " + request.getNewPlannedDate() + " (" + request.getReason() + ")",
                incident != null ? incident.getId() : null);
        return WorkOrderResponse.from(saved);
    }

    @Override
    public WorkOrderResponse updateWorkOrderStatus(Long workOrderId, WorkOrderStatus status) {
        WorkOrder order = findWorkOrder(workOrderId);
        order.setStatus(status);
        WorkOrder saved = workOrderRepository.save(order);
        return WorkOrderResponse.from(saved);
    }

    @Override
    public void deleteWorkOrder(Long id) {
        if (!workOrderRepository.existsById(id)) {
            throw new ResourceNotFoundException("Work order not found with id: " + id);
        }
        workOrderRepository.deleteById(id);
    }

    private WorkOrder findWorkOrder(Long id) {
        return workOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found with id: " + id));
    }

    private Technician findTechnician(Long technicianId) {
        return technicianRepository.findById(technicianId)
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + technicianId));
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
}
