package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.InterventionResponse;
import com.smartcity.urbanincident.dto.ProgressRequest;
import com.smartcity.urbanincident.service.InterventionService;
import com.smartcity.urbanincident.service.MediaStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/interventions")
@RequiredArgsConstructor
@Tag(name = "Interventions", description = "Technician: perform the repair, update progress, record the result")
public class InterventionController {

    private final InterventionService interventionService;
    private final MediaStorageService mediaStorageService;

    @PostMapping("/start")
    @PreAuthorize("hasAnyRole('TECHNICAL_TEAM', 'ADMIN')")
    @Operation(summary = "Technician: start the intervention of an assigned work order")
    public ResponseEntity<InterventionResponse> startIntervention(@RequestParam Long workOrderId) {
        return new ResponseEntity<>(interventionService.startIntervention(workOrderId), HttpStatus.CREATED);
    }

    @PatchMapping("/{id}/progress")
    @PreAuthorize("hasAnyRole('TECHNICAL_TEAM', 'ADMIN')")
    @Operation(summary = "Technician: update progress (0-100%). At 100% with a result the repair is completed")
    public ResponseEntity<InterventionResponse> updateProgress(
            @PathVariable Long id, @Valid @RequestBody ProgressRequest request) {
        return ResponseEntity.ok(interventionService.updateProgress(id, request));
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('TECHNICAL_TEAM', 'ADMIN')")
    @Operation(summary = "Technician: record the final result (work order COMPLETED, incident RESOLVED)")
    public ResponseEntity<InterventionResponse> completeIntervention(
            @PathVariable Long id, @Valid @RequestBody ProgressRequest request) {
        return ResponseEntity.ok(interventionService.completeIntervention(id, request));
    }

    @PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TECHNICAL_TEAM', 'ADMIN', 'CITIZEN')")
    @Operation(summary = "Technician: upload result photos")
    public ResponseEntity<InterventionResponse> uploadResultPhotos(
            @PathVariable Long id,
            @RequestPart("files") List<MultipartFile> files) {
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            urls.add(mediaStorageService.store(file));
        }
        return ResponseEntity.ok(interventionService.addResultPhotos(id, urls));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an intervention by id")
    public ResponseEntity<InterventionResponse> getInterventionById(@PathVariable Long id) {
        return ResponseEntity.ok(interventionService.getInterventionById(id));
    }

    @GetMapping
    @Operation(summary = "List all interventions")
    public ResponseEntity<List<InterventionResponse>> getAllInterventions() {
        return ResponseEntity.ok(interventionService.getAllInterventions());
    }

    @GetMapping("/work-order/{workOrderId}")
    @Operation(summary = "Intervention of a work order")
    public ResponseEntity<InterventionResponse> getInterventionByWorkOrder(@PathVariable Long workOrderId) {
        return ResponseEntity.ok(interventionService.getInterventionByWorkOrder(workOrderId));
    }

    @GetMapping("/technician/{technicianId}")
    @Operation(summary = "Technician: my interventions")
    public ResponseEntity<List<InterventionResponse>> getInterventionsByTechnician(@PathVariable Long technicianId) {
        return ResponseEntity.ok(interventionService.getInterventionsByTechnician(technicianId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteIntervention(@PathVariable Long id) {
        interventionService.deleteIntervention(id);
        return ResponseEntity.noContent().build();
    }
}
