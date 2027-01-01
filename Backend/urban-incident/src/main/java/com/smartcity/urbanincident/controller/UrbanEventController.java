package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.UrbanEventResponse;
import com.smartcity.urbanincident.entity.UrbanEvent;
import com.smartcity.urbanincident.service.UrbanEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/urban-events")
@RequiredArgsConstructor
@Tag(name = "Urban Events — Root Cause Detective", description = "Common-cause detection across different incidents")
public class UrbanEventController {

    private final UrbanEventService urbanEventService;

    @PostMapping("/detect")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Run common-cause detection now (also runs automatically on new reports)")
    public ResponseEntity<Map<String, Integer>> detect() {
        int created = urbanEventService.detectEvents();
        return ResponseEntity.ok(Map.of("created", created));
    }

    @GetMapping
    @Operation(summary = "List detected urban events (optional ?status=DETECTED|CONFIRMED|REJECTED)")
    public ResponseEntity<List<UrbanEventResponse>> list(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(urbanEventService.listEvents(status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Event detail with its related incidents")
    public ResponseEntity<UrbanEventResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(urbanEventService.getEvent(id));
    }

    @PatchMapping("/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Responsible: confirm the common-cause hypothesis")
    public ResponseEntity<UrbanEvent> confirm(@PathVariable Long id) {
        return ResponseEntity.ok(urbanEventService.confirmEvent(id));
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Responsible: reject the hypothesis (incidents are unlinked)")
    public ResponseEntity<UrbanEvent> reject(@PathVariable Long id) {
        return ResponseEntity.ok(urbanEventService.rejectEvent(id));
    }
}
