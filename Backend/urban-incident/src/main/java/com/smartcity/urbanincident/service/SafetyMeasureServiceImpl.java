package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.SafetyMeasureRequest;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.Notification;
import com.smartcity.urbanincident.entity.SafetyMeasure;
import com.smartcity.urbanincident.enums.NotificationType;
import com.smartcity.urbanincident.enums.RecipientType;
import com.smartcity.urbanincident.exception.BusinessException;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.SafetyMeasureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class SafetyMeasureServiceImpl implements SafetyMeasureService {

    private final SafetyMeasureRepository safetyMeasureRepository;
    private final IncidentRepository incidentRepository;
    private final NotificationService notificationService;
    private final PushService pushService;

    private static final List<String> ALLOWED_TYPES = List.of(
            "WARNING_SIGNS", "TEMPORARY_BARRIERS", "ACCESS_RESTRICTION", "URGENT_INSPECTION", "OTHER");
    private static final List<String> ALLOWED_STATUSES = List.of(
            "REQUESTED", "IN_PROGRESS", "COMPLETED", "CANCELLED");

    @Override
    public SafetyMeasure create(Long incidentId, SafetyMeasureRequest request) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + incidentId));
        String type = request.getMeasureType() == null ? "" : request.getMeasureType().trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(type)) {
            throw new BusinessException("measureType must be one of " + ALLOWED_TYPES);
        }
        SafetyMeasure measure = new SafetyMeasure();
        measure.setIncidentId(incidentId);
        measure.setMeasureType(type);
        measure.setDescription(request.getDescription());
        measure.setResponsible(request.getResponsible());
        measure.setStatus("REQUESTED");
        if (request.getDeadline() != null && !request.getDeadline().isBlank()) {
            try {
                measure.setDeadline(LocalDateTime.parse(request.getDeadline().trim()));
            } catch (Exception ignored) {
                // keep null deadline
            }
        }
        SafetyMeasure saved = safetyMeasureRepository.save(measure);

        Notification notification = new Notification();
        notification.setRecipientId(incident.getCitizenId());
        notification.setRecipientType(RecipientType.CITIZEN);
        notification.setMessage("Temporary safety measures are being implemented for \""
                + incident.getTitle() + "\" while the permanent repair is prepared ("
                + type.replace('_', ' ') + ").");
        notification.setNotificationType(NotificationType.IN_APP);
        notification.setIsRead(false);
        notification.setIncidentId(incidentId);
        notificationService.createNotification(notification);
        pushService.sendToCitizen(incident.getCitizenId(), "Temporary safety measures",
                "Protection is being organised for \"" + incident.getTitle() + "\"", incidentId);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SafetyMeasure> listByIncident(Long incidentId) {
        return safetyMeasureRepository.findByIncidentIdOrderByCreatedAtDesc(incidentId);
    }

    @Override
    public SafetyMeasure updateStatus(Long id, String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new BusinessException("status must be one of " + ALLOWED_STATUSES);
        }
        SafetyMeasure measure = safetyMeasureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Safety measure not found with id: " + id));
        measure.setStatus(normalized);
        if ("COMPLETED".equals(normalized) && measure.getCompletedAt() == null) {
            measure.setCompletedAt(LocalDateTime.now());
        }
        return safetyMeasureRepository.save(measure);
    }

    @Override
    public void delete(Long id) {
        if (!safetyMeasureRepository.existsById(id)) {
            throw new ResourceNotFoundException("Safety measure not found with id: " + id);
        }
        safetyMeasureRepository.deleteById(id);
    }
}
