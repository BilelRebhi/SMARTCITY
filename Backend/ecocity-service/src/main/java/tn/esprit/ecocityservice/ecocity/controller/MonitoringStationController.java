package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.dto.StationRequest;
import tn.esprit.ecocityservice.ecocity.dto.StationResponse;
import tn.esprit.ecocityservice.ecocity.dto.StationStatusRequest;
import tn.esprit.ecocityservice.ecocity.service.MonitoringStationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Monitoring stations", description = "Virtual stations per zone")
@RestController
@RequestMapping("/api/monitoring-stations")
@RequiredArgsConstructor
public class MonitoringStationController {

    private final MonitoringStationService stationService;

    @Operation(summary = "List monitoring stations", description = "Optional filter: zoneId.")
    @ApiResponse(responseCode = "200", description = "Stations, filtered by zone when zoneId is given")
    @GetMapping
    public List<StationResponse> findAll(@RequestParam(required = false) Long zoneId) {
        return stationService.findAll(zoneId);
    }

    @Operation(summary = "Get a monitoring station")
    @ApiResponse(responseCode = "200", description = "The station")
    @ApiResponse(responseCode = "404", description = "Station not found")
    @GetMapping("/{id}")
    public StationResponse findById(@PathVariable Long id) {
        return stationService.findById(id);
    }

    @Operation(summary = "Create a virtual monitoring station", description = "Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "201", description = "Station created; the Location header points to it")
    @ApiResponse(responseCode = "400", description = "Invalid body (missing code or name, coordinates out of range)")
    @ApiResponse(responseCode = "404", description = "Zone not found")
    @ApiResponse(responseCode = "409", description = "A station with this code already exists")
    @PostMapping
    public ResponseEntity<StationResponse> create(@Valid @RequestBody StationRequest request) {
        StationResponse created = stationService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update a monitoring station", description = "Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "200", description = "Station updated")
    @ApiResponse(responseCode = "400", description = "Invalid body")
    @ApiResponse(responseCode = "404", description = "Station or zone not found")
    @ApiResponse(responseCode = "409", description = "Another station already has this code")
    @PutMapping("/{id}")
    public StationResponse update(@PathVariable Long id, @Valid @RequestBody StationRequest request) {
        return stationService.update(id, request);
    }

    @Operation(summary = "Activate or deactivate a station", description = "Only ACTIVE stations produce simulated readings. Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "200", description = "Status changed")
    @ApiResponse(responseCode = "400", description = "Missing or unknown status")
    @ApiResponse(responseCode = "404", description = "Station not found")
    @PatchMapping("/{id}/status")
    public StationResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StationStatusRequest request) {
        return stationService.updateStatus(id, request.status());
    }

    @Operation(summary = "Delete a monitoring station", description = "Role: ADMIN.")
    @ApiResponse(responseCode = "204", description = "Station deleted")
    @ApiResponse(responseCode = "404", description = "Station not found")
    @ApiResponse(responseCode = "409", description = "The station already has readings")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        stationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
