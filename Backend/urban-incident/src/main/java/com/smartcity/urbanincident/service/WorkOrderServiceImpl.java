package com.smartcity.urbanincident.service;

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

    @Override
    public WorkOrderResponse createWorkOrder(WorkOrderRequest request) {
        Incident incident = incidentRepository.findById(request.getIncidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + request.getIncidentId()));

        // Business rule (photo): one work order per task/incident.
        boolean alreadyHasActive = workOrderRepository.findByIncidentId(incident.getId()).stream()
                .anyMatch(w -> w.getStatus() != WorkOrderStatus.CANCELLED);
        if (alreadyHasActive) {
            throw new BusinessException("This incident already has a work order (one work order per incident).",
                    HttpStatus.CONFLICT);
        }
        // Business rule (photo): only an accepted incident can be organized into an intervention.
        if (incident.getStatus() != IncidentStatus.ACCEPTED) {
            throw new BusinessException("A work order can only be created for an ACCEPTED incident. "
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

        if (request.getTechnicianId() != null) {
            Technician technician = findTechnician(request.getTechnicianId());
            order.setTechnicianId(technician.getId());
            order.setStatus(WorkOrderStatus.ASSIGNED);
            incident.setStatus(IncidentStatus.ASSIGNED);
            incidentRepository.save(incident);
            notify(technician.getId(), RecipientType.TECHNICIAN,
                    "New intervention assigned: \"" + order.getTitle() + "\" - " + incident.getTitle());
        }
        WorkOrder saved = workOrderRepository.save(order);
        // Keep the inverse side in sync for DTO mapping within the same transaction.
        if (incident.getWorkOrders() != null) {
            incident.getWorkOrders().add(saved);
        }
        notify(incident.getCitizenId(), RecipientType.CITIZEN,
                "Your incident \"" + incident.getTitle() + "\" is being organized: work order \"" + saved.getTitle() + "\" created.");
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
        order.setTechnicianId(technician.getId());
        order.setStatus(WorkOrderStatus.ASSIGNED);
        WorkOrder saved = workOrderRepository.save(order);

        Incident incident = order.getIncident();
        if (incident != null && incident.getStatus() == IncidentStatus.ACCEPTED) {
            incident.setStatus(IncidentStatus.ASSIGNED);
            incidentRepository.save(incident);
        }
        notify(technician.getId(), RecipientType.TECHNICIAN,
                "You were assigned to work order \"" + saved.getTitle() + "\""
                        + (saved.getPlannedDate() != null ? " planned on " + saved.getPlannedDate() : "") + ".");
        return WorkOrderResponse.from(saved);
    }

    @Override
    public WorkOrderResponse scheduleWorkOrder(Long workOrderId, ScheduleRequest request) {
        WorkOrder order = findWorkOrder(workOrderId);
        if (request.getPlannedDate() != null) {
            order.setPlannedDate(request.getPlannedDate());
        }
        if (request.getStartTime() != null) {
            order.setStartTime(request.getStartTime());
        }
        if (request.getEstimatedDuration() != null) {
            order.setEstimatedDuration(request.getEstimatedDuration());
        }
        return WorkOrderResponse.from(workOrderRepository.save(order));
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

    private void notify(Long recipientId, RecipientType type, String message) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId == null ? 0L : recipientId);
        notification.setRecipientType(type);
        notification.setMessage(message);
        notification.setNotificationType(NotificationType.IN_APP);
        notification.setIsRead(false);
        notificationService.createNotification(notification);
    }
}
