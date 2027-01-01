package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.dto.ThresholdRequest;
import tn.esprit.ecocityservice.ecocity.dto.ThresholdResponse;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.service.ThresholdService;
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

@Tag(name = "Thresholds", description = "Limit per indicator (ABOVE or BELOW) that raises pollution alerts")
@RestController
@RequestMapping("/api/thresholds")
@RequiredArgsConstructor
public class ThresholdController {

    private final ThresholdService thresholdService;

    @Operation(summary = "List thresholds", description = "Optional filters: indicator, active.")
    @ApiResponse(responseCode = "200", description = "Thresholds matching the filters")
    @GetMapping
    public List<ThresholdResponse> findAll(@RequestParam(required = false) Indicator indicator,
                                           @RequestParam(required = false) Boolean active) {
        return thresholdService.findAll(indicator, active);
    }

    @Operation(summary = "Get a threshold")
    @ApiResponse(responseCode = "200", description = "The threshold")
    @ApiResponse(responseCode = "404", description = "Threshold not found")
    @GetMapping("/{id}")
    public ThresholdResponse findById(@PathVariable Long id) {
        return thresholdService.findById(id);
    }

    @Operation(summary = "Create a threshold", description = "direction ABOVE (default) raises an alert when a reading is greater than the limit, BELOW when it is lower. Only one active threshold per indicator. Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "201", description = "Threshold created; the Location header points to it")
    @ApiResponse(responseCode = "400", description = "Invalid body (limit not positive, unit not matching the indicator)")
    @ApiResponse(responseCode = "409", description = "An active threshold already exists for this indicator")
    @PostMapping
    public ResponseEntity<ThresholdResponse> create(@Valid @RequestBody ThresholdRequest request) {
        ThresholdResponse created = thresholdService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Configure a threshold", description = "Change the limit, severity or direction, or pause it with active=false. Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "200", description = "Threshold updated")
    @ApiResponse(responseCode = "400", description = "Invalid body")
    @ApiResponse(responseCode = "404", description = "Threshold not found")
    @ApiResponse(responseCode = "409", description = "Another active threshold exists for this indicator")
    @PutMapping("/{id}")
    public ThresholdResponse update(@PathVariable Long id, @Valid @RequestBody ThresholdRequest request) {
        return thresholdService.update(id, request);
    }

    @Operation(summary = "Delete a threshold", description = "Role: ADMIN.")
    @ApiResponse(responseCode = "204", description = "Threshold deleted")
    @ApiResponse(responseCode = "404", description = "Threshold not found")
    @ApiResponse(responseCode = "409", description = "Pollution alerts still refer to this threshold")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        thresholdService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
