package com.urbanpulse.smartplacesservice.controller;

import com.urbanpulse.smartplacesservice.dto.facility.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.service.PublicFacilityService;

import com.urbanpulse.smartplacesservice.exception.BookingConflictException;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smartPlaces/facilities")
@RequiredArgsConstructor
public class PublicFacilityController {

    private final PublicFacilityService service;

    @ExceptionHandler(BookingConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ProblemDetail conflict(BookingConflictException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PublicFacilityResponse create(
            @Valid @RequestBody PublicFacilityRequest request) {

        return service.createFacility(request);
    }

    @GetMapping
    public List<PublicFacilityResponse> getAll() {
        return service.getAllFacilities();
    }

    @GetMapping("/{id}")
    public PublicFacilityResponse getById(@PathVariable Long id) {
        return service.getFacilityById(id);
    }

    @PutMapping("/{id}")
    public PublicFacilityResponse update(
            @PathVariable Long id,
            @Valid @RequestBody PublicFacilityRequest request) {

        return service.updateFacility(id, request);
    }

    @GetMapping("/type/{type}")
    public List<PublicFacilityResponse> getByType(
            @PathVariable FacilityType type) {

        return service.getFacilitiesByType(type);
    }

    @GetMapping("/status/{status}")
    public List<PublicFacilityResponse> getByStatus(
            @PathVariable FacilityStatus status) {

        return service.getFacilitiesByStatus(status);
    }

    @GetMapping("/search")
    public List<PublicFacilityResponse> search(
            @RequestParam String name) {

        return service.searchFacilities(name);
    }

    @GetMapping("/manager/{managerId}")
    public List<PublicFacilityResponse> getByManager(
            @PathVariable String managerId) {

        return service.getFacilitiesByManager(managerId);
    }

    @PatchMapping("/{id}/status")
    public PublicFacilityResponse updateStatus(
            @PathVariable Long id,
            @RequestParam FacilityStatus status) {

        return service.updateStatus(id, status);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteFacility(id);
    }
}