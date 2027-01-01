package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.dto.AlertRequest;
import tn.esprit.ecocityservice.ecocity.dto.AlertResponse;
import tn.esprit.ecocityservice.ecocity.dto.AlertStatusRequest;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.service.PollutionAlertService;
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

@Tag(name = "Pollution alerts", description = "Alerts raised when a reading breaches its threshold")
@RestController
@RequestMapping("/api/pollution-alerts")
@RequiredArgsConstructor
public class PollutionAlertController {

    private final PollutionAlertService alertService;

    @Operation(summary = "List pollution alerts",
            description = "Newest first. Optional filters: status (one or several, for example "
                    + "status=OPEN,ACKNOWLEDGED for the alerts still to handle) and zoneId.")
    @ApiResponse(responseCode = "200", description = "Alerts matching the filters")
    @ApiResponse(responseCode = "400", description = "Unknown status value")
    @GetMapping
    public List<AlertResponse> findAll(@RequestParam(required = false) List<AlertStatus> status,
                                       @RequestParam(required = false) Long zoneId) {
        return alertService.findAll(status, zoneId);
    }

    @Operation(summary = "Get a pollution alert")
    @ApiResponse(responseCode = "200", description = "The alert")
    @ApiResponse(responseCode = "404", description = "Alert not found")
    @GetMapping("/{id}")
    public AlertResponse findById(@PathVariable Long id) {
        return alertService.findById(id);
    }

    @Operation(summary = "Raise an alert manually", description = "Alerts are normally raised automatically when a reading is recorded. Publishes PollutionAlertRaised on RabbitMQ. Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "201", description = "Alert raised; the Location header points to it")
    @ApiResponse(responseCode = "400", description = "The reading does not breach the threshold, or indicators differ")
    @ApiResponse(responseCode = "404", description = "Reading or threshold not found")
    @ApiResponse(responseCode = "409", description = "The reading already has an alert, or the station already has an OPEN alert for this indicator")
    @PostMapping
    public ResponseEntity<AlertResponse> create(@Valid @RequestBody AlertRequest request) {
        AlertResponse created = alertService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Acknowledge or resolve an alert", description = "Allowed: OPEN -> ACKNOWLEDGED -> RESOLVED, or OPEN -> RESOLVED. Resolving publishes PollutionAlertResolved on RabbitMQ. Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "200", description = "Status changed")
    @ApiResponse(responseCode = "400", description = "Missing or unknown status")
    @ApiResponse(responseCode = "404", description = "Alert not found")
    @ApiResponse(responseCode = "409", description = "Transition not allowed from the current status")
    @PatchMapping("/{id}/status")
    public AlertResponse updateStatus(@PathVariable Long id, @Valid @RequestBody AlertStatusRequest request) {
        return alertService.updateStatus(id, request.status());
    }

    @Operation(summary = "Delete a pollution alert", description = "Role: ADMIN.")
    @ApiResponse(responseCode = "204", description = "Alert deleted")
    @ApiResponse(responseCode = "404", description = "Alert not found")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        alertService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
