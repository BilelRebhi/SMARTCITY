package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.PredictionResponse;
import com.smartcity.urbanincident.entity.PredictionAlert;
import com.smartcity.urbanincident.service.PredictiveMaintenanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/predictive-maintenance")
@RequiredArgsConstructor
@Tag(name = "Predictive Maintenance", description = "Explainable failure-risk scoring from incident history (7-day horizon)")
public class PredictiveMaintenanceController {

    private final PredictiveMaintenanceService predictiveService;

    @PostMapping("/refresh")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Recompute predictions for every asset and raise alerts above 60%")
    public ResponseEntity<Map<String, Integer>> refresh() {
        return ResponseEntity.ok(Map.of("predictions", predictiveService.refreshPredictions()));
    }

    @GetMapping("/predictions")
    @Operation(summary = "Latest risk per asset, highest first")
    public ResponseEntity<List<PredictionResponse>> predictions() {
        return ResponseEntity.ok(predictiveService.listPredictions());
    }

    @PostMapping("/assets/{assetId}/predict")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Score one asset now")
    public ResponseEntity<PredictionResponse> predict(@PathVariable Long assetId) {
        return ResponseEntity.ok(predictiveService.predictForAsset(assetId));
    }

    @GetMapping("/alerts")
    @Operation(summary = "Prediction alerts (optional ?status=OPEN|...)")
    public ResponseEntity<List<PredictionAlert>> alerts(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(predictiveService.listAlerts(status));
    }

    @PatchMapping("/alerts/{id}/decide")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Decide an alert: MONITORING | INSPECTION_SCHEDULED | DISMISSED ...")
    public ResponseEntity<PredictionAlert> decide(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(predictiveService.decideAlert(id, body.get("decision"), body.get("notes")));
    }

    @PostMapping("/alerts/{id}/preventive-work-order")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a preventive work order from an alert (reuses the incident flow)")
    public ResponseEntity<Map<String, Object>> preventive(@PathVariable Long id,
                                                          @RequestBody(required = false) Map<String, Long> body) {
        Long technicianId = body == null ? null : body.get("technicianId");
        return ResponseEntity.ok(predictiveService.createPreventiveWorkOrder(id, technicianId));
    }
}
