package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.IncidentResponse;
import com.smartcity.urbanincident.dto.UrbanEventResponse;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.Notification;
import com.smartcity.urbanincident.entity.UrbanEvent;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.NotificationType;
import com.smartcity.urbanincident.enums.RecipientType;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.UrbanEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Urban Root Cause Detective.
 * Groups *different* incidents (not duplicates) that appeared close in time
 * and space and likely share one cause — e.g. heavy rain causing flooding,
 * a traffic-light outage and water infiltration in the same district.
 * Incidents keep their identity; they only reference the event.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UrbanEventServiceImpl implements UrbanEventService {

    private final UrbanEventRepository eventRepository;
    private final IncidentRepository incidentRepository;
    private final NotificationService notificationService;
    private final PushService pushService;

    static final double CLUSTER_RADIUS_M = 2500;
    static final long WINDOW_HOURS = 12;
    static final int MIN_CLUSTER = 3;

    @Override
    public int detectEvents() {
        LocalDateTime since = LocalDateTime.now().minusHours(WINDOW_HOURS);
        List<IncidentStatus> active = List.of(IncidentStatus.REPORTED, IncidentStatus.UNDER_REVIEW,
                IncidentStatus.ACCEPTED, IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS, IncidentStatus.REOPENED);
        List<Incident> recent = incidentRepository.findByStatusIn(active).stream()
                .filter(i -> i.getCreatedAt() != null && i.getCreatedAt().isAfter(since))
                .filter(i -> i.getLatitude() != null && i.getLongitude() != null)
                .sorted(Comparator.comparing(Incident::getCreatedAt))
                .toList();

        Set<Long> alreadyLinked = new HashSet<>();
        int created = 0;
        for (Incident seed : recent) {
            if (seed.getUrbanEventId() != null) continue;
            List<Incident> cluster = recent.stream()
                    .filter(i -> i.getUrbanEventId() == null)
                    .filter(i -> Math.abs(java.time.Duration.between(seed.getCreatedAt(), i.getCreatedAt()).toHours()) <= WINDOW_HOURS)
                    .filter(i -> IncidentServiceImpl.distanceMeters(seed.getLatitude(), seed.getLongitude(), i.getLatitude(), i.getLongitude()) <= CLUSTER_RADIUS_M)
                    .toList();
            if (cluster.size() < MIN_CLUSTER) continue;

            Set<String> categories = cluster.stream().map(i -> i.getCategory().name()).collect(Collectors.toSet());
            // A cluster of one single category is handled by duplicate/support logic, not a root-cause event.
            if (categories.size() < 2) continue;

            UrbanEvent event = buildHypothesis(cluster);
            UrbanEvent saved = eventRepository.save(event);
            for (Incident member : cluster) {
                member.setUrbanEventId(saved.getId());
                incidentRepository.save(member);
                alreadyLinked.add(member.getId());
            }
            created++;

            Notification notification = new Notification();
            notification.setRecipientId(0L);
            notification.setRecipientType(RecipientType.ADMIN);
            notification.setMessage("Possible common cause detected: \"" + saved.getTitle()
                    + "\" — " + cluster.size() + " related incidents. Please confirm or reject the hypothesis.");
            notification.setNotificationType(NotificationType.IN_APP);
            notification.setIsRead(false);
            notification.setIncidentId(cluster.get(0).getId());
            notificationService.createNotification(notification);
            pushService.sendToAdmins("Possible common cause detected", saved.getTitle(), cluster.get(0).getId());
        }
        return created;
    }

    private UrbanEvent buildHypothesis(List<Incident> cluster) {
        String allText = cluster.stream()
                .map(i -> ((i.getTitle() == null ? "" : i.getTitle()) + " " + (i.getDescription() == null ? "" : i.getDescription())).toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(" "));
        Set<String> cats = cluster.stream().map(i -> i.getCategory().name()).collect(Collectors.toSet());

        String type;
        String title;
        String hypothesis;
        String action;
        if (containsAny(allText, "flood", "rain", "inundation", "pluie", "water") || cats.contains("WATER_LEAK")) {
            type = "HEAVY_RAIN";
            title = "Heavy rain event";
            hypothesis = "These incidents may be related to the same heavy rainfall event (flooding, outages and infiltration appearing together).";
            action = "Request a coordinated municipal inspection and check drainage in the zone.";
        } else if (containsAny(allText, "power", "electric", "blackout", "feu", "signal")) {
            type = "POWER_OUTAGE";
            title = "Power / signalling disruption";
            hypothesis = "Several failures appeared together, which suggests a shared power or signalling cause rather than isolated faults.";
            action = "Ask the electricity provider to inspect the zone and prioritise signal restoration.";
        } else {
            type = "CONCURRENT_INCIDENTS";
            title = "Concurrent incidents in the same zone";
            hypothesis = "Different problems appeared in the same area within a few hours; a common cause is possible and worth a joint inspection.";
            action = "Send one coordinated inspection team to the zone.";
        }

        double lat = cluster.stream().mapToDouble(Incident::getLatitude).average().orElse(0);
        double lng = cluster.stream().mapToDouble(Incident::getLongitude).average().orElse(0);
        String zone = cluster.stream().map(Incident::getAddress).filter(Objects::nonNull).findFirst().orElse("Detected zone");

        UrbanEvent event = new UrbanEvent();
        event.setTitle(title);
        event.setEventType(type);
        event.setDescription(cluster.size() + " related incidents detected within " + WINDOW_HOURS
                + "h in a ~" + Math.round(CLUSTER_RADIUS_M) + " m zone. Categories: " + String.join(", ", cats) + ".");
        event.setHypothesis(hypothesis);
        event.setSuggestedAction(action);
        event.setZone(zone);
        event.setStartDate(cluster.stream().map(Incident::getCreatedAt).min(Comparator.naturalOrder()).orElse(LocalDateTime.now()));
        event.setEndDate(cluster.stream().map(Incident::getCreatedAt).max(Comparator.naturalOrder()).orElse(LocalDateTime.now()));
        event.setStatus("DETECTED");
        event.setLatitude(lat);
        event.setLongitude(lng);
        return event;
    }

    private boolean containsAny(String text, String... words) {
        for (String w : words) {
            if (text.contains(w)) return true;
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UrbanEventResponse> listEvents(String status) {
        List<UrbanEvent> events = (status == null || status.isBlank())
                ? eventRepository.findAllByOrderByStartDateDesc()
                : eventRepository.findByStatusOrderByStartDateDesc(status);
        return events.stream().map(e -> toResponse(e)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UrbanEventResponse getEvent(Long id) {
        return toResponse(findEvent(id));
    }

    @Override
    public UrbanEvent confirmEvent(Long id) {
        UrbanEvent event = findEvent(id);
        event.setStatus("CONFIRMED");
        return eventRepository.save(event);
    }

    @Override
    public UrbanEvent rejectEvent(Long id) {
        UrbanEvent event = findEvent(id);
        event.setStatus("REJECTED");
        // Unlink members so detection can re-evaluate them later.
        for (Incident incident : incidentRepository.findAll()) {
            if (id.equals(incident.getUrbanEventId())) {
                incident.setUrbanEventId(null);
                incidentRepository.save(incident);
            }
        }
        return eventRepository.save(event);
    }

    private UrbanEventResponse toResponse(UrbanEvent event) {
        List<IncidentResponse> members = incidentRepository.findAll().stream()
                .filter(i -> event.getId().equals(i.getUrbanEventId()))
                .sorted(Comparator.comparing(Incident::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(IncidentResponse::from)
                .toList();
        return UrbanEventResponse.from(event, members);
    }

    private UrbanEvent findEvent(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Urban event not found with id: " + id));
    }
}
