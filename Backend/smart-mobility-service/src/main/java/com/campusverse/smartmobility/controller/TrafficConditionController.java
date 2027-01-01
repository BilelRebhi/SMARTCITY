package com.campusverse.smartmobility.controller;

import com.campusverse.smartmobility.dto.TrafficConditionRequest;
import com.campusverse.smartmobility.dto.TrafficConditionResponse;
import com.campusverse.smartmobility.service.TrafficConditionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/traffic")
@RequiredArgsConstructor
public class TrafficConditionController {

    private final TrafficConditionService service;

    @PostMapping
    public ResponseEntity<TrafficConditionResponse> create(@Valid @RequestBody TrafficConditionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public ResponseEntity<List<TrafficConditionResponse>> findAll(
            @RequestParam(required = false) Long roadSegmentId) {
        if (roadSegmentId != null) {
            return ResponseEntity.ok(service.findByRoadSegment(roadSegmentId));
        }
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TrafficConditionResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TrafficConditionResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody TrafficConditionRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
