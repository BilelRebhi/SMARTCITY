package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.SafetyMeasureRequest;
import com.smartcity.urbanincident.entity.SafetyMeasure;
import com.smartcity.urbanincident.service.SafetyMeasureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/incidents/{incidentId}/safety-measures")
@RequiredArgsConstructor
@Tag(name = "Safety Measures — Emergency Mitigation", description = "Temporary protection while the permanent repair is pending")
public class SafetyMeasureController {

    private final SafetyMeasureService safetyMeasureService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Request a temporary safety measure (citizen is notified)")
    public ResponseEntity<SafetyMeasure> create(@PathVariable Long incidentId,
                                                @Valid @RequestBody SafetyMeasureRequest request) {
        return new ResponseEntity<>(safetyMeasureService.create(incidentId, request), HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "List safety measures of an incident")
    public ResponseEntity<List<SafetyMeasure>> list(@PathVariable Long incidentId) {
        return ResponseEntity.ok(safetyMeasureService.listByIncident(incidentId));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT', 'TECHNICAL_TEAM')")
    @Operation(summary = "Update measure status: REQUESTED | IN_PROGRESS | COMPLETED | CANCELLED")
    public ResponseEntity<SafetyMeasure> updateStatus(@PathVariable Long incidentId, @PathVariable Long id,
                                                      @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(safetyMeasureService.updateStatus(id, body.get("status")));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long incidentId, @PathVariable Long id) {
        safetyMeasureService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
