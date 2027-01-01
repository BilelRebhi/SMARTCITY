package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.PredictionResponse;
import com.smartcity.urbanincident.entity.*;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.WorkOrderStatus;
import com.smartcity.urbanincident.exception.BusinessException;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Predictive Maintenance v1 (no IoT hardware required): an explainable,
 * deterministic risk score from the incident history of each asset zone.
 * Factors are always listed — the score never pretends to be a trained ML model.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PredictiveMaintenanceServiceImpl implements PredictiveMaintenanceService {

    private final CityAssetRepository assetRepository;
    private final MaintenancePredictionRepository predictionRepository;
    private final PredictionAlertRepository alertRepository;
    private final IncidentRepository incidentRepository;
    private final WorkOrderRepository workOrderRepository;
    private final NotificationService notificationService;
    private final PushService pushService;

    static final int ALERT_THRESHOLD = 60;

    @Override
    public int refreshPredictions() {
        int created = 0;
        for (CityAsset asset : assetRepository.findAll()) {
            MaintenancePrediction prediction = scoreAsset(asset);
            predictionRepository.save(prediction);
            created++;
            if (prediction.getRiskPercent() >= ALERT_THRESHOLD
                    && !alertRepository.existsByPredictionIdAndStatus(prediction.getId(), "OPEN")) {
                PredictionAlert alert = new PredictionAlert();
                alert.setPredictionId(prediction.getId());
                alert.setAssetId(asset.getId());
                alert.setRiskPercent(prediction.getRiskPercent());
                alert.setStatus("OPEN");
                alertRepository.save(alert);

                Notification notification = new Notification();
                notification.setRecipientId(0L);
                notification.setRecipientType(com.smartcity.urbanincident.enums.RecipientType.ADMIN);
                notification.setMessage("Predictive alert: " + asset.getCode() + " (" + asset.getName()
                        + ") at " + prediction.getRiskPercent() + "% failure risk in 7 days — consider a preventive inspection.");
                notification.setNotificationType(com.smartcity.urbanincident.enums.NotificationType.IN_APP);
                notification.setIsRead(false);
                notificationService.createNotification(notification);
                pushService.sendToAdmins("Predictive alert — " + asset.getCode(),
                        prediction.getRiskPercent() + "% failure risk (7 days)", null);
            }
        }
        return created;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PredictionResponse> listPredictions() {
        // Latest prediction per asset, highest risk first.
        Map<Long, MaintenancePrediction> latest = new LinkedHashMap<>();
        for (MaintenancePrediction p : predictionRepository.findAllByOrderByRiskPercentDesc()) {
            latest.putIfAbsent(p.getAssetId(), p);
        }
        return latest.values().stream()
                .map(p -> PredictionResponse.from(p, getAsset(p.getAssetId()), countPastFailures(getAsset(p.getAssetId()))))
                .sorted(Comparator.comparingInt(PredictionResponse::getRiskPercent).reversed())
                .toList();
    }

    @Override
    public PredictionResponse predictForAsset(Long assetId) {
        CityAsset asset = getAsset(assetId);
        MaintenancePrediction prediction = scoreAsset(asset);
        MaintenancePrediction saved = predictionRepository.save(prediction);
        return PredictionResponse.from(saved, asset, countPastFailures(asset));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PredictionAlert> listAlerts(String status) {
        if (status == null || status.isBlank()) return alertRepository.findAllByOrderByCreatedAtDesc();
        return alertRepository.findByStatusOrderByRiskPercentDesc(status.trim().toUpperCase(Locale.ROOT));
    }

    @Override
    public PredictionAlert decideAlert(Long alertId, String decision, String notes) {
        PredictionAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Prediction alert not found with id: " + alertId));
        String normalized = decision == null ? "" : decision.trim().toUpperCase(Locale.ROOT);
        alert.setStatus(normalized);
        alert.setDecisionNotes(notes);
        return alertRepository.save(alert);
    }

    @Override
    public Map<String, Object> createPreventiveWorkOrder(Long alertId, Long technicianId) {
        PredictionAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Prediction alert not found with id: " + alertId));
        CityAsset asset = getAsset(alert.getAssetId());

        // Find (or create) a linked incident so the existing work-order flow is reused — no parallel system.
        Incident incident = incidentRepository.findAll().stream()
                .filter(i -> i.getLatitude() != null
                        && IncidentServiceImpl.distanceMeters(asset.getLatitude(), asset.getLongitude(), i.getLatitude(), i.getLongitude()) <= 60)
                .filter(i -> i.getStatus() == IncidentStatus.ACCEPTED || i.getStatus() == IncidentStatus.ASSIGNED)
                .findFirst()
                .orElseGet(() -> {
                    Incident created = new Incident();
                    created.setTitle("Preventive maintenance — " + asset.getCode());
                    created.setDescription("Predictive alert at " + alert.getRiskPercent()
                            + "% failure risk. Inspection requested before failure.");
                    created.setCategory(switch (asset.getType()) {
                        case "STREET_LIGHT" -> com.smartcity.urbanincident.enums.IncidentCategory.STREET_LIGHT;
                        case "ROAD" -> com.smartcity.urbanincident.enums.IncidentCategory.ROAD_DAMAGE;
                        default -> com.smartcity.urbanincident.enums.IncidentCategory.OTHER;
                    });
                    created.setLatitude(asset.getLatitude());
                    created.setLongitude(asset.getLongitude());
                    created.setAddress(asset.getAddress());
                    created.setCitizenId(0L);
                    created.setCitizenName("Predictive Maintenance System");
                    created.setStatus(IncidentStatus.ACCEPTED);
                    created.setPriority(com.smartcity.urbanincident.enums.Priority.HIGH);
                    return incidentRepository.save(created);
                });

        boolean hasActive = workOrderRepository.findByIncidentId(incident.getId()).stream()
                .anyMatch(w -> w.getStatus() != WorkOrderStatus.CANCELLED && w.getStatus() != WorkOrderStatus.COMPLETED);
        WorkOrder order = null;
        if (!hasActive) {
            order = new WorkOrder();
            order.setIncident(incident);
            order.setTitle("Preventive inspection — " + asset.getCode());
            order.setDescription("Inspect " + asset.getName() + " (failure risk " + alert.getRiskPercent() + "%).");
            order.setPriority(com.smartcity.urbanincident.enums.Priority.HIGH);
            order.setStatus(technicianId != null ? WorkOrderStatus.ASSIGNED : WorkOrderStatus.PENDING);
            order.setTechnicianId(technicianId);
            order.setPlannedDate(LocalDateTime.now().plusDays(1).toLocalDate());
            order = workOrderRepository.save(order);
        }

        alert.setStatus("PREVENTIVE_WORK_ORDER_CREATED");
        alertRepository.save(alert);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("alertId", alert.getId());
        out.put("incidentId", incident.getId());
        out.put("workOrderId", order == null ? null : order.getId());
        out.put("assetCode", asset.getCode());
        return out;
    }

    // ------------------------------------------------------------------ scoring

    private MaintenancePrediction scoreAsset(CityAsset asset) {
        int failures = countPastFailures(asset);
        int score = 8;
        List<String> factors = new ArrayList<>();

        if (failures >= 3) {
            score += 45;
            factors.add("Multiple previous failures (" + failures + " in the last 6 months at this asset)");
        } else if (failures == 2) {
            score += 28;
            factors.add("Repeated failures (2 in the last 6 months)");
        } else if (failures == 1) {
            score += 14;
            factors.add("One failure in the last 6 months");
        } else {
            factors.add("No recent failure history for this asset");
        }

        long recent = incidentRepository.findAll().stream()
                .filter(i -> i.getLatitude() != null
                        && IncidentServiceImpl.distanceMeters(asset.getLatitude(), asset.getLongitude(), i.getLatitude(), i.getLongitude()) <= 60)
                .filter(i -> i.getCreatedAt() != null && i.getCreatedAt().isAfter(LocalDateTime.now().minusDays(30)))
                .count();
        if (recent >= 2) {
            score += 18;
            factors.add("Abnormal recent activity (" + recent + " incidents in 30 days near the asset)");
        }

        if ("DEGRADED".equals(asset.getStatus())) {
            score += 22;
            factors.add("Asset currently marked DEGRADED in the twin");
        }
        if ("UNDER_REPAIR".equals(asset.getStatus())) {
            score += 12;
            factors.add("Asset already under repair — elevated residual risk");
        }

        long openNear = incidentRepository.findAll().stream()
                .filter(i -> i.getLatitude() != null
                        && IncidentServiceImpl.distanceMeters(asset.getLatitude(), asset.getLongitude(), i.getLatitude(), i.getLongitude()) <= 60)
                .filter(i -> List.of(IncidentStatus.REPORTED, IncidentStatus.ACCEPTED, IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS).contains(i.getStatus()))
                .count();
        if (openNear >= 2) {
            score += 10;
            factors.add(openNear + " still-open incident(s) recorded at this exact spot");
        }

        int risk = Math.max(3, Math.min(97, score));
        String level = risk >= 80 ? "CRITICAL" : risk >= 60 ? "AT_RISK" : risk >= 30 ? "MONITORING" : "LOW";

        MaintenancePrediction prediction = new MaintenancePrediction();
        prediction.setAssetId(asset.getId());
        prediction.setRiskPercent(risk);
        prediction.setRiskLevel(level);
        prediction.setHorizonDays(7);
        prediction.setContributingFactors(factors);
        prediction.setCreatedBy("MODEL");
        return prediction;
    }

    private int countPastFailures(CityAsset asset) {
        LocalDateTime sixMonthsAgo = LocalDateTime.now().minusMonths(6);
        return (int) incidentRepository.findAll().stream()
                .filter(i -> i.getLatitude() != null
                        && IncidentServiceImpl.distanceMeters(asset.getLatitude(), asset.getLongitude(), i.getLatitude(), i.getLongitude()) <= 60)
                .filter(i -> i.getCreatedAt() != null && i.getCreatedAt().isAfter(sixMonthsAgo))
                .filter(i -> List.of(IncidentStatus.RESOLVED, IncidentStatus.VERIFIED, IncidentStatus.CLOSED, IncidentStatus.REOPENED).contains(i.getStatus())
                        || i.isDanger())
                .count();
    }

    private CityAsset getAsset(Long id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("City asset not found with id: " + id));
    }
}
