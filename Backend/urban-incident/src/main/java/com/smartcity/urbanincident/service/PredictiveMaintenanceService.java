package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.PredictionResponse;
import com.smartcity.urbanincident.entity.PredictionAlert;

import java.util.List;

/** Predictive Maintenance: explainable failure-risk scoring from incident history (+ optional IoT hooks later). */
public interface PredictiveMaintenanceService {

    /** (Re)compute predictions for every monitored asset and raise alerts above threshold. */
    int refreshPredictions();

    List<PredictionResponse> listPredictions();

    PredictionResponse predictForAsset(Long assetId);

    List<PredictionAlert> listAlerts(String status);

    PredictionAlert decideAlert(Long alertId, String decision, String notes);

    /** Creates a preventive work order from an alert (reuses the existing work-order flow). */
    java.util.Map<String, Object> createPreventiveWorkOrder(Long alertId, Long technicianId);
}
