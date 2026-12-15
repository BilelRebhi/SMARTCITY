package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.Notification;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.NotificationType;
import com.smartcity.urbanincident.enums.RecipientType;
import com.smartcity.urbanincident.repository.IncidentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SLA countdown watcher (runs hourly, plus a daily auto-verification pass):
 * - less than 10 hours left before the deadline -> orange alert to the responsible;
 * - deadline passed -> red "Overdue" alert to the responsible;
 * - RESOLVED for more than 5 days without a citizen answer -> auto-verified Closed.
 * Finished repairs (RESOLVED/CLOSED) stop the countdown: no alert is ever sent for them.
 */
@Component
@RequiredArgsConstructor
@Transactional
@Slf4j
public class SlaMonitorService {

    private final IncidentRepository incidentRepository;
    private final NotificationService notificationService;
    private final ResolutionConfirmationService confirmationService;
    private final PushService pushService;

    private static final List<IncidentStatus> ACTIVE = List.of(
            IncidentStatus.ACCEPTED, IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS, IncidentStatus.REOPENED);

    @Scheduled(initialDelay = 60_000, fixedDelay = 3_600_000)
    public void checkDeadlines() {
        LocalDateTime now = LocalDateTime.now();
        for (Incident incident : incidentRepository.findByStatusIn(ACTIVE)) {
            if (incident.getDeadlineAt() == null) continue;
            if (now.isAfter(incident.getDeadlineAt())) {
                if (!incident.isSlaOverdueNotified()) {
                    incident.setSlaOverdueNotified(true);
                    incidentRepository.save(incident);
                    notifyAdmin(incident, "SLA OVERDUE: \"" + incident.getTitle() + "\" missed its fix-by deadline ("
                            + incident.getDeadlineAt() + "). Please react (reassign / escalate).");
                }
            } else if (incident.getDeadlineAt().isBefore(now.plusHours(10)) && !incident.isSla10hNotified()) {
                incident.setSla10hNotified(true);
                incidentRepository.save(incident);
                notifyAdmin(incident, "SLA warning: less than 10 hours left to fix \"" + incident.getTitle()
                        + "\" (deadline " + incident.getDeadlineAt() + ").");
            }
        }
    }

    @Scheduled(initialDelay = 120_000, fixedDelay = 86_400_000)
    public void autoVerify() {
        int closed = confirmationService.autoVerifyStaleResolutions();
        if (closed > 0) {
            log.info("Auto-verified {} stale RESOLVED incident(s) to CLOSED.", closed);
        }
    }

    private void notifyAdmin(Incident incident, String message) {
        Notification notification = new Notification();
        notification.setRecipientId(0L);
        notification.setRecipientType(RecipientType.ADMIN);
        notification.setMessage(message);
        notification.setNotificationType(NotificationType.IN_APP);
        notification.setIsRead(false);
        notification.setIncidentId(incident.getId());
        notificationService.createNotification(notification);
        pushService.sendToAdmins("SLA alert", message, incident.getId());
    }
}
