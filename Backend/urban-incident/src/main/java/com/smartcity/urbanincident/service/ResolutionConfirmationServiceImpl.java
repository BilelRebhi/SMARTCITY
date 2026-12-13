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
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ResolutionConfirmationServiceImpl implements ResolutionConfirmationService {

    private final ResolutionConfirmationRepository confirmationRepository;
    private final IncidentRepository incidentRepository;
    private final NotificationService notificationService;

    @Override
    public ResolutionConfirmation createConfirmation(ResolutionConfirmation confirmation) {
        ConfirmationRequest request = new ConfirmationRequest();
        request.setIncidentId(confirmation.getIncidentId());
        request.setIsResolved(confirmation.getIsResolved());
        request.setFeedback(confirmation.getFeedback());
        request.setConfirmedBy(confirmation.getConfirmedBy());
        return verify(request);
    }

    @Override
    public ResolutionConfirmation verify(ConfirmationRequest request) {
        Incident incident = incidentRepository.findById(request.getIncidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + request.getIncidentId()));

        // Business rule (photo): resolution verification happens only after the technician records a result.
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
        ResolutionConfirmation saved = confirmationRepository.save(confirmation);

        boolean resolved = Boolean.TRUE.equals(request.getIsResolved());
        // Keep the inverse side in sync for DTO mapping within the same transaction.
        incident.setResolutionConfirmation(saved);
        incident.setStatus(resolved ? IncidentStatus.VERIFIED : IncidentStatus.IN_PROGRESS);
        incidentRepository.save(incident);

        notificationService.createNotification(buildNotification(
                incident.getCitizenId(),
                RecipientType.CITIZEN,
                resolved
                        ? "Resolution verified for \"" + incident.getTitle() + "\". Thank you!"
                        : "Resolution was not confirmed for \"" + incident.getTitle() + "\". The team will resume work."));
        return saved;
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
