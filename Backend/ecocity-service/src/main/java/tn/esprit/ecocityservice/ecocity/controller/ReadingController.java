package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.dto.ReadingRequest;
import tn.esprit.ecocityservice.ecocity.dto.ReadingResponse;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.service.ReadingService;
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
import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "Readings", description = "Air quality and noise measurements")
@RestController
@RequestMapping("/api/readings")
@RequiredArgsConstructor
public class ReadingController {

    private final ReadingService readingService;

    @Operation(summary = "List readings (history and trends)", description = "Newest first. Optional filters: stationId, indicator, from, to (ISO date-time).")
    @ApiResponse(responseCode = "200", description = "Readings matching the filters")
    @ApiResponse(responseCode = "400", description = "'from' is after 'to', or a filter has the wrong format")
    @GetMapping
    public List<ReadingResponse> findAll(
            @RequestParam(required = false) Long stationId,
            @RequestParam(required = false) Indicator indicator,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return readingService.findAll(stationId, indicator, from, to);
    }

    @Operation(summary = "Latest reading of each station and indicator",
            description = "What the dashboard shows: one reading per station and indicator, newest first. "
                    + "Much lighter than the full history, which grows with every simulated reading.")
    @ApiResponse(responseCode = "200", description = "One reading per station and indicator")
    @GetMapping("/latest")
    public List<ReadingResponse> latest() {
        return readingService.findLatest();
    }

    @Operation(summary = "Get a reading")
    @ApiResponse(responseCode = "200", description = "The reading")
    @ApiResponse(responseCode = "404", description = "Reading not found")
    @GetMapping("/{id}")
    public ReadingResponse findById(@PathVariable Long id) {
        return readingService.findById(id);
    }

    @Operation(summary = "Record a reading", description = "If the value breaches the active threshold of its indicator, a pollution alert is raised and published on RabbitMQ (one OPEN alert per station and indicator). Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "201", description = "Reading recorded; the Location header points to it")
    @ApiResponse(responseCode = "400", description = "Invalid body (negative value, unit not matching the indicator, date in the future)")
    @ApiResponse(responseCode = "404", description = "Station not found")
    @PostMapping
    public ResponseEntity<ReadingResponse> create(@Valid @RequestBody ReadingRequest request) {
        ReadingResponse created = readingService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Correct a reading", description = "Roles: MUNICIPAL_AGENT, ADMIN.")
    @ApiResponse(responseCode = "200", description = "Reading updated")
    @ApiResponse(responseCode = "400", description = "Invalid body")
    @ApiResponse(responseCode = "404", description = "Reading or station not found")
    @PutMapping("/{id}")
    public ReadingResponse update(@PathVariable Long id, @Valid @RequestBody ReadingRequest request) {
        return readingService.update(id, request);
    }

    @Operation(summary = "Delete a reading", description = "Role: ADMIN.")
    @ApiResponse(responseCode = "204", description = "Reading deleted")
    @ApiResponse(responseCode = "404", description = "Reading not found")
    @ApiResponse(responseCode = "409", description = "The reading raised a pollution alert; delete the alert first")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        readingService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
