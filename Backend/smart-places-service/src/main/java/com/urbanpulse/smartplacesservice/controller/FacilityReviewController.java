package com.urbanpulse.smartplacesservice.controller;

import com.urbanpulse.smartplacesservice.dto.review.*;
import com.urbanpulse.smartplacesservice.service.FacilityReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smartPlaces/reviews")
@RequiredArgsConstructor
public class FacilityReviewController {

    private final FacilityReviewService service;

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ProblemDetail forbidden(AccessDeniedException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, error.getMessage());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityReviewResponse create(
            @Valid @RequestBody FacilityReviewRequest request) {

        return service.createReview(request);
    }

    @GetMapping
    public List<FacilityReviewResponse> getAll() {
        return service.getAllReviews();
    }

    @GetMapping("/{id}")
    public FacilityReviewResponse getById(@PathVariable Long id) {
        return service.getReviewById(id);
    }

    @PutMapping("/{id}")
    public FacilityReviewResponse update(
            @PathVariable Long id,
            @Valid @RequestBody FacilityReviewUpdateRequest request) {

        return service.updateReview(id, request);
    }

    // Same gateway-authorized path, with a private, non-cacheable view for the JWT subject.
    @GetMapping(value = "/facility/{facilityId}", params = "eligibility=true")
    public ResponseEntity<ReviewEligibilityResponse> eligibility(@PathVariable Long facilityId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.eligibility(facilityId));
    }

    @GetMapping(value = "/facility/{facilityId}", params = "!eligibility")
    public List<FacilityReviewResponse> getByFacility(
            @PathVariable Long facilityId) {

        return service.getReviewsByFacility(facilityId);
    }

    @GetMapping("/citizen/{citizenId}")
    public List<FacilityReviewResponse> getByCitizen(
            @PathVariable String citizenId) {

        return service.getReviewsByCitizen(citizenId);
    }

    @GetMapping("/facility/{facilityId}/average")
    public RatingResponse getAverageRating(@PathVariable Long facilityId) {
        return service.getAverageRating(facilityId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteReview(id);
    }
}