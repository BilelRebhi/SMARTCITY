package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.DashboardStats;
import com.smartcity.urbanincident.dto.IncidentRequest;
import com.smartcity.urbanincident.dto.IncidentResponse;
import com.smartcity.urbanincident.dto.ReviewRequest;
import com.smartcity.urbanincident.dto.TimelineEvent;
import com.smartcity.urbanincident.dto.TrafficConditionDTO;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.service.IncidentService;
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
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
@Tag(name = "Incidents", description = "Citizen reporting, agent review and status tracking")
public class IncidentController {

    private final IncidentService incidentService;
    private final MediaStorageService mediaStorageService;

    @PostMapping
    @PreAuthorize("hasAnyRole('CITIZEN', 'ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Citizen: report an incident (description, photos URLs, pin location)")
    public ResponseEntity<IncidentResponse> reportIncident(@Valid @RequestBody IncidentRequest request) {
        return new ResponseEntity<>(incidentService.reportIncident(request), HttpStatus.CREATED);
    }

    @PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('CITIZEN', 'ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Citizen: upload photos for an incident")
    public ResponseEntity<IncidentResponse> uploadPhotos(
            @PathVariable Long id,
            @RequestPart("files") List<MultipartFile> files) {
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            urls.add(mediaStorageService.store(file));
        }
        return ResponseEntity.ok(incidentService.addPhotos(id, urls));
    }

    @PatchMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Municipality agent: accept or reject, set category and priority")
    public ResponseEntity<IncidentResponse> reviewIncident(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(incidentService.reviewIncident(id, request));
    }

    @GetMapping("/queue/agent")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Municipality agent: incidents waiting for review")
    public ResponseEntity<List<IncidentResponse>> agentQueue() {
        return ResponseEntity.ok(incidentService.getAgentQueue());
    }

    @GetMapping("/queue/admin")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Municipality responsible: accepted incidents to organize")
    public ResponseEntity<List<IncidentResponse>> adminQueue() {
        return ResponseEntity.ok(incidentService.getAdminQueue());
    }

    @GetMapping("/{id}/timeline")
    @Operation(summary = "Citizen: track status timeline of an incident")
    public ResponseEntity<List<TimelineEvent>> timeline(@PathVariable Long id) {
        return ResponseEntity.ok(incidentService.getTimeline(id));
    }

    @GetMapping("/stats")
    @Operation(summary = "Dashboard counters")
    public ResponseEntity<DashboardStats> stats() {
        return ResponseEntity.ok(incidentService.getDashboardStats());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Incident> updateIncident(@PathVariable Long id, @RequestBody Incident incident) {
        return ResponseEntity.ok(incidentService.updateIncident(id, incident));
    }

    @GetMapping("/traffic")
    public ResponseEntity<List<TrafficConditionDTO>> getTrafficConditions() {
        return ResponseEntity.ok(incidentService.getTrafficConditions());
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentResponse> getIncidentById(@PathVariable Long id) {
        return ResponseEntity.ok(incidentService.getIncidentResponse(id));
    }

    @GetMapping
    public ResponseEntity<List<IncidentResponse>> getAllIncidents() {
        return ResponseEntity.ok(incidentService.getAllIncidentResponses());
    }

    @GetMapping("/citizen/{citizenId}")
    @Operation(summary = "Citizen: list my reports and track status")
    public ResponseEntity<List<IncidentResponse>> getIncidentsByCitizen(@PathVariable Long citizenId) {
        return ResponseEntity.ok(incidentService.getIncidentResponsesByCitizen(citizenId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<IncidentResponse>> getIncidentsByStatus(@PathVariable IncidentStatus status) {
        return ResponseEntity.ok(incidentService.getIncidentResponsesByStatus(status));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT', 'TECHNICAL_TEAM')")
    public ResponseEntity<Incident> updateIncidentStatus(@PathVariable Long id, @RequestParam IncidentStatus status) {
        return ResponseEntity.ok(incidentService.updateIncidentStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteIncident(@PathVariable Long id) {
        incidentService.deleteIncident(id);
        return ResponseEntity.noContent().build();
    }
}
