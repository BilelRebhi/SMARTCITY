package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.ConfirmationRequest;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.Notification;
import com.smartcity.urbanincident.entity.ResolutionConfirmation;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.NotificationType;
import com.smartcity.urbanincident.enums.RecipientType;
import com.smartcity.urbanincident.exception.BusinessException;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.ResolutionConfirmationRepository;
import com.smartcity.urbanincident.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ResolutionConfirmationServiceImpl implements ResolutionConfirmationService {

    private final ResolutionConfirmationRepository confirmationRepository;
    private final IncidentRepository incidentRepository;
    private final WorkOrderRepository workOrderRepository;
    private final NotificationService notificationService;

    @Override
    public ResolutionConfirmation createConfirmation(ResolutionConfirmation confirmation) {
        ConfirmationRequest request = new ConfirmationRequest();
        request.setIncidentId(confirmation.getIncidentId());
        request.setIsResolved(confirmation.getIsResolved());
        request.setFeedback(confirmation.getFeedback());
        request.setConfirmedBy(confirmation.getConfirmedBy());
        request.setPhotoUrls(confirmation.getVerificationPhotoUrls());
        return verify(request);
    }

    @Override
    public ResolutionConfirmation verify(ConfirmationRequest request) {
        Incident incident = incidentRepository.findById(request.getIncidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + request.getIncidentId()));

        // The citizen can only answer after the technician recorded a result with an "after" photo.
        if (incident.getStatus() != IncidentStatus.RESOLVED) {
            throw new BusinessException("Resolution can only be verified after the technician records a result. "
                    + "Current status: " + incident.getStatus());
        }
        if (confirmationRepository.findByIncidentId(incident.getId()).isPresent()) {
            throw new BusinessException("This incident already has a resolution verification.", HttpStatus.CONFLICT);
        }

        ResolutionConfirmation confirmation = new ResolutionConfirmation();
        confirmation.setIncidentId(incident.getId());
        confirmation.setIsResolved(request.getIsResolved());
        confirmation.setFeedback(request.getFeedback());
        confirmation.setConfirmedBy(request.getConfirmedBy());
        confirmation.setVerificationPhotoUrls(request.getPhotoUrls() == null
                ? new ArrayList<>() : new ArrayList<>(request.getPhotoUrls()));
        ResolutionConfirmation saved = confirmationRepository.save(confirmation);

        boolean resolved = Boolean.TRUE.equals(request.getIsResolved());
        incident.setResolutionConfirmation(saved);
        if (resolved) {
            // "Yes, fixed" -> Closed (the countdown story ends here).
            incident.setStatus(IncidentStatus.CLOSED);
            incidentRepository.save(incident);
            notificationService.createNotification(buildNotification(
                    incident.getCitizenId(), RecipientType.CITIZEN,
                    "Thank you! \"" + incident.getTitle() + "\" is now CLOSED.",
                    incident.getId()));
        } else {
            // "No, still broken" -> Reopened: back to the responsible for a follow-up work order.
            incident.setStatus(IncidentStatus.REOPENED);
            incidentRepository.save(incident);
            notificationService.createNotification(buildNotification(
                    incident.getCitizenId(), RecipientType.CITIZEN,
                    "Sorry about \"" + incident.getTitle() + "\" — it is REOPENED, the responsible will plan a follow-up repair.",
                    incident.getId()));
            notificationService.createNotification(buildNotification(
                    0L, RecipientType.ADMIN,
                    "Resolution disputed for \"" + incident.getTitle() + "\" (reopened) — please create a follow-up work order.",
                    incident.getId()));
        }
        return saved;
    }

    @Override
    public int autoVerifyStaleResolutions() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(5);
        int closed = 0;
        for (Incident incident : incidentRepository.findByStatus(IncidentStatus.RESOLVED)) {
            if (confirmationRepository.findByIncidentId(incident.getId()).isPresent()) continue;
            boolean stale = workOrderRepository.findByIncidentId(incident.getId()).stream()
                    .filter(wo -> wo.getIntervention() != null && wo.getIntervention().getCompletedAt() != null)
                    .anyMatch(wo -> wo.getIntervention().getCompletedAt().isBefore(cutoff));
            if (!stale) continue;

            ResolutionConfirmation confirmation = new ResolutionConfirmation();
            confirmation.setIncidentId(incident.getId());
            confirmation.setIsResolved(true);
            confirmation.setFeedback("No citizen answer within 5 days — auto-verified by the system.");
            confirmation.setConfirmedBy("System");
            ResolutionConfirmation saved = confirmationRepository.save(confirmation);

            incident.setResolutionConfirmation(saved);
            incident.setStatus(IncidentStatus.CLOSED);
            incidentRepository.save(incident);
            closed++;

            notificationService.createNotification(buildNotification(
                    incident.getCitizenId(), RecipientType.CITIZEN,
                    "\"" + incident.getTitle() + "\" was auto-verified as fixed after 5 days without an answer and is now CLOSED.",
                    incident.getId()));
        }
        return closed;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResolutionConfirmation> getConfirmationById(Long id) {
        return confirmationRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResolutionConfirmation> getConfirmationByIncident(Long incidentId) {
        return confirmationRepository.findByIncidentId(incidentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResolutionConfirmation> getAllConfirmations() {
        return confirmationRepository.findAll();
    }

    @Override
    public void deleteConfirmation(Long id) {
        if (!confirmationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Confirmation not found with id: " + id);
        }
        confirmationRepository.deleteById(id);
    }

    private Notification buildNotification(Long recipientId, RecipientType type, String message, Long incidentId) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId == null ? 0L : recipientId);
        notification.setRecipientType(type);
        notification.setMessage(message);
        notification.setNotificationType(NotificationType.IN_APP);
        notification.setIsRead(false);
        notification.setIncidentId(incidentId);
        return notification;
    }
}
