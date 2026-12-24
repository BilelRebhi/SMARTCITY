package com.campusverse.smartmobility.controller;

import com.campusverse.smartmobility.dto.AccessibilityFeedbackRequest;
import com.campusverse.smartmobility.dto.AccessibilityFeedbackResponse;
import com.campusverse.smartmobility.service.AccessibilityFeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedbacks")
@RequiredArgsConstructor
public class AccessibilityFeedbackController {

    private final AccessibilityFeedbackService service;

    @PostMapping
    public ResponseEntity<AccessibilityFeedbackResponse> create(@Valid @RequestBody AccessibilityFeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public ResponseEntity<List<AccessibilityFeedbackResponse>> findAll(
            @RequestParam(required = false) Long placeId) {
        if (placeId != null) {
            return ResponseEntity.ok(service.findByPlace(placeId));
        }
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccessibilityFeedbackResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AccessibilityFeedbackResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AccessibilityFeedbackRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
