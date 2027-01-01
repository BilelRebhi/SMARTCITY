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
import java.util.Map;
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
    private final MediaStorageService mediaStorageService;
    private final EvidenceService evidenceService;
    private final UrbanEventService urbanEventService;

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
        incident.setDanger(request.isDanger());
        incident.setStructuredDetails(request.getStructuredDetails());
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
                "Your report \"" + saved.getTitle() + "\" was received. Tracking status: REPORTED.",
                saved.getId()
        ));
        notifyMobilityIfTrafficRelated(saved);
        // Evidence fingerprints for every photo URL already attached.
        if (saved.getPhotoUrls() != null) {
            for (String url : saved.getPhotoUrls()) {
                try {
                    evidenceService.register(saved.getId(), url);
                } catch (Exception ignored) {
                    // Evidence is best-effort; never block a citizen report.
                }
            }
        }
        // Root Cause Detective: a new report may complete a common-cause cluster.
        try {
            urbanEventService.detectEvents();
            Incident refreshed = incidentRepository.findById(saved.getId()).orElse(saved);
            if (refreshed.getUrbanEventId() != null) {
                saved.setUrbanEventId(refreshed.getUrbanEventId());
            }
        } catch (Exception ignored) {
            // Detection is best-effort.
        }
        return saved;
    }

    @Override
    public IncidentResponse addPhotos(Long id, List<String> photoUrls) {
        Incident incident = findIncident(id);
        if (incident.getPhotoUrls() == null) {
            incident.setPhotoUrls(new ArrayList<>());
        }
        incident.getPhotoUrls().addAll(photoUrls);
        Incident saved = incidentRepository.save(incident);
        for (String url : photoUrls) {
            try {
                evidenceService.register(id, url);
            } catch (Exception ignored) {
                // best-effort evidence registration
            }
        }
        return IncidentResponse.from(saved);
    }

    @Override
    public IncidentResponse reviewIncident(Long id, ReviewRequest request) {
        Incident incident = findIncident(id);
        if (incident.getStatus() != IncidentStatus.REPORTED && incident.getStatus() != IncidentStatus.UNDER_REVIEW) {
            throw new BusinessException("Only reported incidents can be reviewed. Current status: " + incident.getStatus());
        }
        String decision = request.getDecision().trim().toUpperCase(Locale.ROOT);
        if (request.getCategory() != null) {
            incident.setCategory(request.getCategory());
        }
        incident.setPriority(request.getPriority() == null ? Priority.MEDIUM : request.getPriority());
        incident.setSeverity(request.getSeverity());
        incident.setReviewedBy(request.getReviewedBy() == null ? "Municipal Agent" : request.getReviewedBy());
        incident.setReviewedAt(LocalDateTime.now());

        if ("ACCEPT".equals(decision) || "ACCEPTED".equals(decision)) {
            incident.setStatus(IncidentStatus.ACCEPTED);
            incident.setRejectionReason(null);
            // SLA: the system sets the "fix before" deadline from the priority the agent chose.
            incident.setDeadlineAt(LocalDateTime.now().plusDays(slaDays(incident.getPriority())));
            incident.setSla10hNotified(false);
            incident.setSlaOverdueNotified(false);
            // Recurrence: same place (~25 m), same type, repaired within the last 6 months?
            incident.setRecurrenceCount(countPriorRepairs(incident) + 1);
            notificationService.createNotification(buildNotification(
                    incident.getCitizenId(),
                    RecipientType.CITIZEN,
                    "Good news: your incident \"" + incident.getTitle() + "\" was accepted. Priority: " + incident.getPriority()
                            + " - fix planned before " + incident.getDeadlineAt().toLocalDate() + ".",
                    incident.getId()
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
                    "Your incident \"" + incident.getTitle() + "\" was rejected: " + request.getRejectionReason(),
                    incident.getId()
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
        // Danger first: "Someone could get hurt" reports jump to the top of the agent queue.
        return incidentRepository.findByStatusIn(List.of(IncidentStatus.REPORTED, IncidentStatus.UNDER_REVIEW))
                .stream()
                .sorted(Comparator.comparing(Incident::isDanger, Comparator.reverseOrder())
                        .thenComparing(Incident::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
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
            if (order.getPlannedDate() != null) {
                events.add(new TimelineEvent(
                        "MUNICIPALITY RESPONSIBLE",
                        "Repair scheduled",
                        "Visit planned " + order.getPlannedDate() + (order.getStartTime() != null ? " at " + order.getStartTime() : ""),
                        incident.getUpdatedAt()
                ));
            }
            if (order.getIntervention() != null) {
                events.add(new TimelineEvent(
                        "TECHNICIAN",
                        "On site",
                        order.getIntervention().getWorkDescription(),
                        order.getIntervention().getStartDateTime()
                ));
                if (order.getIntervention().getCompletedAt() != null) {
                    events.add(new TimelineEvent(
                            "TECHNICIAN",
                            "Fixed (result recorded)",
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
                .inProgress(incidentRepository.countByStatus(IncidentStatus.IN_PROGRESS)
                        + incidentRepository.countByStatus(IncidentStatus.ASSIGNED)
                        + incidentRepository.countByStatus(IncidentStatus.REOPENED))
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

    /** SLA delay in days per priority — the agent chooses the priority, the system counts. */
    static long slaDays(Priority priority) {
        if (priority == null) return 5;
        return switch (priority) {
            case CRITICAL -> 1;
            case HIGH -> 2;
            case MEDIUM -> 5;
            case LOW -> 10;
        };
    }

    /** Older incidents at the same place (~25 m), same category, repaired (RESOLVED/VERIFIED/CLOSED) in the last 6 months. */
    private int countPriorRepairs(Incident current) {
        if (current.getLatitude() == null || current.getLongitude() == null || current.getCategory() == null) {
            return 0;
        }
        java.time.LocalDateTime sixMonthsAgo = LocalDateTime.now().minusMonths(6);
        int count = 0;
        for (Incident other : incidentRepository.findAll()) {
            if (other.getId() != null && other.getId().equals(current.getId())) continue;
            if (other.getCategory() != current.getCategory()) continue;
            if (!List.of(IncidentStatus.RESOLVED, IncidentStatus.VERIFIED, IncidentStatus.CLOSED).contains(other.getStatus())) continue;
            if (other.getCreatedAt() == null || other.getCreatedAt().isBefore(sixMonthsAgo)) continue;
            if (distanceMeters(current.getLatitude(), current.getLongitude(), other.getLatitude(), other.getLongitude()) <= 25) {
                count++;
            }
        }
        return count;
    }

    static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double earth = 6371000d;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return earth * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    @Override
    public IncidentResponse supportIncident(Long id) {
        Incident incident = findIncident(id);
        incident.setSupportCount(incident.getSupportCount() + 1);
        return IncidentResponse.from(incidentRepository.save(incident));
    }

    @Override
    public IncidentResponse markDanger(Long id) {
        Incident incident = findIncident(id);
        incident.setDanger(true);
        return IncidentResponse.from(incidentRepository.save(incident));
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> getNearbyIncidents(double latitude, double longitude, IncidentCategory category, double radiusMeters) {
        List<IncidentStatus> active = List.of(IncidentStatus.REPORTED, IncidentStatus.UNDER_REVIEW,
                IncidentStatus.ACCEPTED, IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS,
                IncidentStatus.RESOLVED, IncidentStatus.REOPENED);
        return incidentRepository.findByStatusIn(active).stream()
                .filter(i -> category == null || i.getCategory() == category)
                .filter(i -> i.getLatitude() != null && i.getLongitude() != null)
                .map(i -> {
                    double d = distanceMeters(latitude, longitude, i.getLatitude(), i.getLongitude());
                    IncidentResponse r = IncidentResponse.from(i);
                    r.setDistanceMeters((double) Math.round(d));
                    return new Object[]{d, r};
                })
                .filter(pair -> (Double) pair[0] <= radiusMeters)
                .sorted(Comparator.comparingDouble(pair -> (Double) pair[0]))
                .map(pair -> (IncidentResponse) pair[1])
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentResponse> getIncidentHistory(Long id) {
        Incident current = findIncident(id);
        if (current.getLatitude() == null || current.getLongitude() == null) {
            return List.of();
        }
        return incidentRepository.findAll().stream()
                .filter(i -> !i.getId().equals(current.getId()))
                .filter(i -> i.getCategory() == current.getCategory())
                .filter(i -> i.getStatus() != IncidentStatus.CANCELLED)
                .filter(i -> i.getLatitude() != null && i.getLongitude() != null)
                .filter(i -> distanceMeters(current.getLatitude(), current.getLongitude(), i.getLatitude(), i.getLongitude()) <= 50)
                .sorted(Comparator.comparing(Incident::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(IncidentResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public com.smartcity.urbanincident.dto.TriageResponse triageIncident(Long id) {
        Incident incident = findIncident(id);
        String titleText = (incident.getTitle() == null ? "" : incident.getTitle()).toLowerCase(Locale.ROOT);
        String descText = (incident.getDescription() == null ? "" : incident.getDescription()).toLowerCase(Locale.ROOT);
        // File names are intentionally NOT scored: names like IMG_2041 are noise. Only citizen text + real pixels count.
        String text = titleText + " " + descText;

        // Human-readable category names for the agent UI.
        Map<String, String> labels = Map.ofEntries(
                Map.entry("STREET_LIGHT", "Street light"),
                Map.entry("ROAD_DAMAGE", "Road damage"),
                Map.entry("WATER_LEAK", "Water leak / flooding"),
                Map.entry("WASTE_MANAGEMENT", "Waste management"),
                Map.entry("PUBLIC_SAFETY", "Public safety"),
                Map.entry("PARK_MAINTENANCE", "Park maintenance"),
                Map.entry("TRAFFIC", "Traffic"),
                Map.entry("VANDALISM", "Vandalism"),
                Map.entry("NOISE_POLLUTION", "Noise pollution"),
                Map.entry("OTHER", "Other"));

        java.util.Map<String, List<String>> keywords = new java.util.LinkedHashMap<>();
        keywords.put("STREET_LIGHT", List.of("street light", "lamp", "lampadaire", "éclairage", "ampoule", "no light", "dark stretch"));
        keywords.put("ROAD_DAMAGE", List.of("pothole", "crater", "nid de poule", "chaussée", "asphalte", "asphalt"));
        keywords.put("WATER_LEAK", List.of("water leak", "flood", "fuite", "inondation", "pipe burst"));
        keywords.put("WASTE_MANAGEMENT", List.of("garbage", "waste", "trash", "déchet", "ordure", "poubelle", "bin overflowing"));
        keywords.put("PUBLIC_SAFETY", List.of("danger", "accident", "exposed wire", "fils exposés", "électrique", "glass"));
        keywords.put("PARK_MAINTENANCE", List.of("park bench", "playground", "banc cassé", "tree fallen", "arbre tombé"));
        keywords.put("TRAFFIC", List.of("traffic light", "traffic signal", "feu de circulation", "bouchon", "traffic jam"));
        keywords.put("VANDALISM", List.of("graffiti", "vandal", "tag"));
        keywords.put("NOISE_POLLUTION", List.of("noise", "bruit", "loud music"));

        // Score text per category; remember the winning clues as read sentences (not raw dumps).
        java.util.Map<String, Integer> scores = new java.util.LinkedHashMap<>();
        java.util.Map<String, List<String>> textHitsByCategory = new java.util.LinkedHashMap<>();
        for (var entry : keywords.entrySet()) {
            List<String> hits = new ArrayList<>();
            for (String kw : entry.getValue()) {
                if (text.contains(kw) && !hits.contains(kw)) hits.add(kw);
            }
            scores.put(entry.getKey(), hits.size());
            textHitsByCategory.put(entry.getKey(), hits);
        }

        // --- Real image analysis on locally uploaded photos (ImageIO) ---
        int analyzed = 0;
        int externalPhotos = 0;
        List<String> imageCluesRaw = new ArrayList<>();
        Map<String, List<String>> imageHitsByCategory = new java.util.LinkedHashMap<>();
        if (incident.getPhotoUrls() != null) {
            for (String url : incident.getPhotoUrls()) {
                if (analyzed >= 3) break;
                byte[] bytes = mediaStorageService.loadBytes(url);
                if (bytes == null) {
                    externalPhotos++;
                    continue;
                }
                try {
                    java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                    if (img == null) {
                        externalPhotos++;
                        continue;
                    }
                    analyzed++;
                    int w = img.getWidth(), h = img.getHeight();
                    int step = Math.max(1, Math.min(w, h) / 60);
                    long count = 0, dark = 0, green = 0, blue = 0;
                    double edgeSum = 0;
                    int prevGray = -1;
                    for (int y = 0; y < h; y += step) {
                        for (int x = 0; x < w; x += step) {
                            int rgb = img.getRGB(x, y);
                            int r = (rgb >> 16) & 0xff, g = (rgb >> 8) & 0xff, b = rgb & 0xff;
                            double lum = 0.299 * r + 0.587 * g + 0.114 * b;
                            if (lum < 50) dark++;
                            if (g > r + 18 && g > b + 18) green++;
                            if (b > r + 18 && b > g + 8) blue++;
                            if (prevGray >= 0) edgeSum += Math.abs(lum - prevGray);
                            prevGray = (int) lum;
                            count++;
                        }
                        prevGray = -1;
                    }
                    if (count == 0) continue;
                    double darkRatio = (double) dark / count;
                    double greenRatio = (double) green / count;
                    double blueRatio = (double) blue / count;
                    double avgEdge = edgeSum / count;
                    if (darkRatio > 0.55) {
                        scores.merge("STREET_LIGHT", 2, Integer::sum);
                        imageHitsByCategory.computeIfAbsent("STREET_LIGHT", k -> new ArrayList<>())
                                .add("Very dark photo (" + Math.round(darkRatio * 100) + "% dark), consistent with a lighting failure at night.");
                    }
                    if (avgEdge > 42) {
                        scores.merge("ROAD_DAMAGE", 2, Integer::sum);
                        imageHitsByCategory.computeIfAbsent("ROAD_DAMAGE", k -> new ArrayList<>())
                                .add("Strong surface texture in the photo, consistent with damaged asphalt.");
                    }
                    if (blueRatio > 0.30) {
                        scores.merge("WATER_LEAK", 2, Integer::sum);
                        imageHitsByCategory.computeIfAbsent("WATER_LEAK", k -> new ArrayList<>())
                                .add("Blue/wet tones dominate the photo (" + Math.round(blueRatio * 100) + "%), suggesting water or flooding.");
                    }
                    if (greenRatio > 0.35) {
                        scores.merge("PARK_MAINTENANCE", 1, Integer::sum);
                        imageHitsByCategory.computeIfAbsent("PARK_MAINTENANCE", k -> new ArrayList<>())
                                .add("Green vegetation dominates the photo (" + Math.round(greenRatio * 100) + "%), suggesting a park/green-space issue.");
                    }
                } catch (Exception ignored) {
                    externalPhotos++;
                }
            }
        }

        // Winner = highest total score; ties keep the citizen's category when it is among the leaders.
        String citizenCategory = incident.getCategory() != null ? incident.getCategory().name() : "OTHER";
        int bestScore = scores.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        String bestCategory = citizenCategory;
        if (scores.getOrDefault(citizenCategory, 0) < bestScore) {
            for (var e : scores.entrySet()) {
                if (e.getValue() == bestScore) {
                    bestCategory = e.getKey();
                    break;
                }
            }
        }

        // Human-readable evidence, ONLY for the winning category.
        List<String> textEvidence = new ArrayList<>();
        List<String> hits = textHitsByCategory.getOrDefault(bestCategory, List.of());
        if (!hits.isEmpty()) {
            String quoted = String.join(", ", hits.stream().limit(4).map(kw -> "“" + kw + "”").toList());
            textEvidence.add("The citizen mentions " + quoted + " — a strong clue for " + labels.getOrDefault(bestCategory, bestCategory) + ".");
        }
        List<String> imageEvidence = new ArrayList<>(imageHitsByCategory.getOrDefault(bestCategory, List.of()));
        if (imageEvidence.isEmpty() && analyzed > 0) {
            imageEvidence.add(analyzed + " uploaded photo(s) analysed — no strong visual signal for the suggested category.");
        }

        List<String> notes = new ArrayList<>();
        int photoCount = incident.getPhotoUrls() == null ? 0 : incident.getPhotoUrls().size();
        if (photoCount == 0) {
            notes.add("No photo attached — suggestion is based on the text only.");
        }
        if (externalPhotos > 0) {
            notes.add(externalPhotos + " photo(s) are external URLs and could not be analysed pixel-by-pixel.");
        }
        if (bestScore == 0) {
            notes.add("No strong clue found — keeping the citizen's category. Please check the photo yourself.");
        }

        boolean dangerWords = text.contains("danger") || text.contains("accident") || text.contains("electric")
                || text.contains("fire") || text.contains("exposed") || incident.isDanger();
        String severity = !dangerWords && !List.of("STREET_LIGHT", "ROAD_DAMAGE", "PUBLIC_SAFETY").contains(bestCategory)
                && !text.contains("deep") && !text.contains("large") ? "MINOR"
                : dangerWords ? "MAJOR" : "MODERATE";
        if (dangerWords) {
            textEvidence.add("Danger wording (" + (incident.isDanger() ? "citizen flagged “Someone could get hurt”, " : "") + "safety risk) — severity raised to MAJOR.");
        }

        int confidence = bestScore == 0 ? 35 : Math.min(92, 50 + bestScore * 12);
        String confidenceLabel = confidence >= 75 ? "High" : confidence >= 55 ? "Medium" : "Low";
        String summary = bestScore == 0
                ? "Recommendation kept from the citizen: " + labels.getOrDefault(bestCategory, bestCategory) + " (low confidence, check the photo)."
                : "Recommended: " + labels.getOrDefault(bestCategory, bestCategory) + " — " + confidenceLabel.toLowerCase()
                        + " confidence, based on the text"
                        + (analyzed > 0 ? " and " + analyzed + " analysed photo(s)." : ".");

        // Legacy flat list: only the winner's evidence as readable sentences (no enum dumps / arrows).
        List<String> reasons = new ArrayList<>();
        reasons.addAll(textEvidence);
        reasons.addAll(imageEvidence);
        reasons.add(summary);

        return com.smartcity.urbanincident.dto.TriageResponse.builder()
                .suggestedCategory(bestCategory)
                .suggestedSeverity(severity)
                .confidencePercent(confidence)
                .confidenceLabel(confidenceLabel)
                .summary(summary)
                .textEvidence(textEvidence)
                .imageEvidence(imageEvidence)
                .notes(notes)
                .reasons(reasons)
                .build();
    }
}
