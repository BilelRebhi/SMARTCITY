package com.campusverse.smartmobility.controller;

import com.campusverse.smartmobility.dto.RoadSegmentRequest;
import com.campusverse.smartmobility.dto.RoadSegmentResponse;
import com.campusverse.smartmobility.enums.RoadStatus;
import com.campusverse.smartmobility.service.RoadSegmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roads")
@RequiredArgsConstructor
public class RoadSegmentController {

    private final RoadSegmentService service;

    @PostMapping
    public ResponseEntity<RoadSegmentResponse> create(@Valid @RequestBody RoadSegmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public ResponseEntity<List<RoadSegmentResponse>> findAll(
            @RequestParam(required = false) RoadStatus status) {
        if (status != null) {
            return ResponseEntity.ok(service.findByStatus(status));
        }
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoadSegmentResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RoadSegmentResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody RoadSegmentRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
