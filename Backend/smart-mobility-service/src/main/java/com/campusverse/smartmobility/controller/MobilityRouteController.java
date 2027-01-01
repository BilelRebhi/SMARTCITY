package com.campusverse.smartmobility.controller;

import com.campusverse.smartmobility.dto.MobilityRouteRequest;
import com.campusverse.smartmobility.dto.MobilityRouteResponse;
import com.campusverse.smartmobility.service.MobilityRouteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class MobilityRouteController {

    private final MobilityRouteService service;

    @PostMapping
    public ResponseEntity<MobilityRouteResponse> create(@Valid @RequestBody MobilityRouteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public ResponseEntity<List<MobilityRouteResponse>> findAll(
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination) {
        if (origin != null && destination != null) {
            return ResponseEntity.ok(service.findByOriginAndDestination(origin, destination));
        }
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MobilityRouteResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MobilityRouteResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody MobilityRouteRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
