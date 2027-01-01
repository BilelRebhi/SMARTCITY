package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.DigitalTwinRequest;
import com.smartcity.urbanincident.entity.CityAsset;
import com.smartcity.urbanincident.entity.SimulationResult;
import com.smartcity.urbanincident.entity.SimulationScenario;
import com.smartcity.urbanincident.service.DigitalTwinService;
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
@RequiredArgsConstructor
@Tag(name = "Digital Twin & Simulation", description = "Ariana pilot district — assets, what-if scenarios, before/after")
public class DigitalTwinController {

    private final DigitalTwinService digitalTwinService;

    @GetMapping("/api/city-assets")
    @Operation(summary = "All twin assets (roads, buildings, schools, hospitals, street lights)")
    public ResponseEntity<List<CityAsset>> assets() {
        return ResponseEntity.ok(digitalTwinService.listAssets());
    }

    @GetMapping("/api/city-assets/{id}")
    public ResponseEntity<CityAsset> asset(@PathVariable Long id) {
        return ResponseEntity.ok(digitalTwinService.getAsset(id));
    }

    @GetMapping("/api/city-pulse")
    @Operation(summary = "Merged live view: assets + incidents + work orders for the twin viewer")
    public ResponseEntity<List<Map<String, Object>>> cityPulse() {
        return ResponseEntity.ok(digitalTwinService.cityPulse());
    }

    @PostMapping("/api/simulations")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Create a virtual scenario (nothing real is changed)")
    public ResponseEntity<SimulationScenario> create(@Valid @RequestBody DigitalTwinRequest request) {
        return new ResponseEntity<>(digitalTwinService.createScenario(request), HttpStatus.CREATED);
    }

    @GetMapping("/api/simulations")
    @Operation(summary = "List scenarios")
    public ResponseEntity<List<SimulationScenario>> list() {
        return ResponseEntity.ok(digitalTwinService.listScenarios());
    }

    @PostMapping("/api/simulations/{id}/run")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Run deterministic impact analysis")
    public ResponseEntity<SimulationResult> run(@PathVariable Long id) {
        return ResponseEntity.ok(digitalTwinService.runSimulation(id));
    }

    @GetMapping("/api/simulations/{id}/compare")
    @Operation(summary = "Before/after state for the twin viewer")
    public ResponseEntity<Map<String, Object>> compare(@PathVariable Long id) {
        return ResponseEntity.ok(digitalTwinService.compare(id));
    }

    @PatchMapping("/api/simulations/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Approve the plan (records the decision; real closure still goes through work orders)")
    public ResponseEntity<SimulationScenario> approve(@PathVariable Long id) {
        return ResponseEntity.ok(digitalTwinService.approveScenario(id));
    }

    @PatchMapping("/api/simulations/{id}/discard")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Discard the simulation")
    public ResponseEntity<SimulationScenario> discard(@PathVariable Long id) {
        return ResponseEntity.ok(digitalTwinService.discardScenario(id));
    }
}
