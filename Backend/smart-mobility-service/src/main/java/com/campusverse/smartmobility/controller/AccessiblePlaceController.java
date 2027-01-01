package com.campusverse.smartmobility.controller;

import com.campusverse.smartmobility.dto.AccessiblePlaceRequest;
import com.campusverse.smartmobility.dto.AccessiblePlaceResponse;
import com.campusverse.smartmobility.service.AccessiblePlaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/places")
@RequiredArgsConstructor
public class AccessiblePlaceController {

    private final AccessiblePlaceService service;

    @PostMapping
    public ResponseEntity<AccessiblePlaceResponse> create(@Valid @RequestBody AccessiblePlaceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public ResponseEntity<List<AccessiblePlaceResponse>> findAll(
            @RequestParam(required = false) String type) {
        if (type != null) {
            return ResponseEntity.ok(service.findByType(type));
        }
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccessiblePlaceResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AccessiblePlaceResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AccessiblePlaceRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
