package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.dto.EnvReportRequest;
import tn.esprit.ecocityservice.ecocity.dto.EnvReportResponse;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.service.EnvReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Environmental reports", description = "Calculated average and maximum values per zone, indicator, and period")
@RestController
@RequestMapping("/api/environmental-reports")
@RequiredArgsConstructor
public class EnvReportController {

    private final EnvReportService reportService;

    @Operation(summary = "List environmental reports", description = "Optional filters: zoneId, indicator, from, to (ISO dates).")
    @ApiResponse(responseCode = "200", description = "Reports matching the filters")
    @ApiResponse(responseCode = "400", description = "'from' is after 'to', or a filter has the wrong format")
    @GetMapping
    public List<EnvReportResponse> findAll(
            @RequestParam(required = false) Long zoneId,
            @RequestParam(required = false) Indicator indicator,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.findAll(zoneId, indicator, from, to);
    }

    @Operation(summary = "Get an environmental report")
    @ApiResponse(responseCode = "200", description = "The report")
    @ApiResponse(responseCode = "404", description = "Report not found")
    @GetMapping("/{id}")
    public EnvReportResponse findById(@PathVariable Long id) {
        return reportService.findById(id);
    }

    @Operation(summary = "Generate a report", description = "Calculates the average and maximum of the VALID readings of a zone and indicator over the period, and stores them. Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "201", description = "Report generated; the Location header points to it")
    @ApiResponse(responseCode = "400", description = "Invalid period, or no valid reading in the period")
    @ApiResponse(responseCode = "404", description = "Zone not found")
    @PostMapping
    public ResponseEntity<EnvReportResponse> create(@Valid @RequestBody EnvReportRequest request) {
        EnvReportResponse created = reportService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Recalculate a report", description = "Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "200", description = "Report recalculated")
    @ApiResponse(responseCode = "400", description = "Invalid period, or no valid reading in the period")
    @ApiResponse(responseCode = "404", description = "Report or zone not found")
    @PutMapping("/{id}")
    public EnvReportResponse update(@PathVariable Long id, @Valid @RequestBody EnvReportRequest request) {
        return reportService.update(id, request);
    }

    @Operation(summary = "Delete an environmental report", description = "Role: ADMIN.")
    @ApiResponse(responseCode = "204", description = "Report deleted")
    @ApiResponse(responseCode = "404", description = "Report not found")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reportService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
