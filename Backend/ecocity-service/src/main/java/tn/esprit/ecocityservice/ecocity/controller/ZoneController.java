package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.dto.ZoneComparisonResponse;
import tn.esprit.ecocityservice.ecocity.dto.ZoneConditionsResponse;
import tn.esprit.ecocityservice.ecocity.dto.ZoneRequest;
import tn.esprit.ecocityservice.ecocity.dto.ZoneResponse;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.service.ZoneService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

@Tag(name = "Zones", description = "City neighborhoods, the citizen's zone and zone comparison")
@RestController
@RequestMapping("/api/zones")
@RequiredArgsConstructor
public class ZoneController {

    private final ZoneService zoneService;

    @Operation(summary = "List all zones")
    @ApiResponse(responseCode = "200", description = "Zones sorted by name")
    @GetMapping
    public List<ZoneResponse> findAll() {
        return zoneService.findAll();
    }

    @Operation(summary = "Conditions in the citizen's zone",
            description = "Calls MS1 (Citizen) with OpenFeign through Eureka to get the citizen's neighborhood, "
                    + "then returns the latest reading of each indicator and the open alerts of that zone. "
                    + "Roles: CITIZEN, MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "200", description = "Latest readings and open alerts of the citizen's zone")
    @ApiResponse(responseCode = "400", description = "The X-Citizen-Id header is missing or not a number")
    @ApiResponse(responseCode = "404", description = "Citizen not found in MS1, no neighborhood, or no zone with that name")
    @ApiResponse(responseCode = "503", description = "MS1 (Citizen service) is unavailable")
    @GetMapping("/my-zone/conditions")
    public ZoneConditionsResponse myZoneConditions(
            @Parameter(description = "Citizen profile id in MS1 (Citizen service)", example = "1")
            @RequestHeader("X-Citizen-Id") Long citizenId) {
        return zoneService.getMyZoneConditions(citizenId);
    }

    @Operation(summary = "Compare neighborhoods",
            description = "Average, maximum and latest value of one indicator in each selected zone, over the same "
                    + "period, plus the number of open alerts. Only VALID readings are counted. "
                    + "Without dates, the period is the last 7 days.")
    @ApiResponse(responseCode = "200", description = "One statistics row per zone, in the requested order")
    @ApiResponse(responseCode = "400", description = "Fewer than two zones, missing indicator, or 'from' after 'to'")
    @ApiResponse(responseCode = "404", description = "One of the zones does not exist")
    @GetMapping("/compare")
    public ZoneComparisonResponse compare(
            @Parameter(description = "At least two different zone ids, for example zoneIds=1,2")
            @RequestParam List<Long> zoneIds,
            @Parameter(description = "Indicator to compare", example = "PM10")
            @RequestParam Indicator indicator,
            @Parameter(description = "First day of the period (ISO date)", example = "2026-12-26")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day of the period (ISO date)", example = "2027-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return zoneService.compare(zoneIds, indicator, from, to);
    }

    @Operation(summary = "Get a zone")
    @ApiResponse(responseCode = "200", description = "The zone")
    @ApiResponse(responseCode = "404", description = "Zone not found")
    @GetMapping("/{id}")
    public ZoneResponse findById(@PathVariable Long id) {
        return zoneService.findById(id);
    }

    @Operation(summary = "Create a zone", description = "Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "201", description = "Zone created; the Location header points to it")
    @ApiResponse(responseCode = "400", description = "Invalid body (name missing or too long, invalid WKT boundary)")
    @ApiResponse(responseCode = "409", description = "A zone with this name already exists")
    @PostMapping
    public ResponseEntity<ZoneResponse> create(@Valid @RequestBody ZoneRequest request) {
        ZoneResponse created = zoneService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update a zone", description = "Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "200", description = "Zone updated")
    @ApiResponse(responseCode = "400", description = "Invalid body")
    @ApiResponse(responseCode = "404", description = "Zone not found")
    @ApiResponse(responseCode = "409", description = "Another zone already has this name")
    @PutMapping("/{id}")
    public ZoneResponse update(@PathVariable Long id, @Valid @RequestBody ZoneRequest request) {
        return zoneService.update(id, request);
    }

    @Operation(summary = "Delete a zone", description = "Role: ADMIN.")
    @ApiResponse(responseCode = "204", description = "Zone deleted")
    @ApiResponse(responseCode = "404", description = "Zone not found")
    @ApiResponse(responseCode = "409", description = "The zone still has monitoring stations or reports")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        zoneService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
