package com.urbanpulse.smartplacesservice.controller;

import com.urbanpulse.smartplacesservice.dto.reservation.*;
import com.urbanpulse.smartplacesservice.dto.common.ReasonRequest;
import com.urbanpulse.smartplacesservice.enums.ReservationStatus;
import com.urbanpulse.smartplacesservice.service.FacilityReservationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smartPlaces/reservations")
@RequiredArgsConstructor
public class FacilityReservationController {

    private final FacilityReservationService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityReservationResponse create(
            @Valid @RequestBody FacilityReservationRequest request) {

        return service.createReservation(request);
    }

    @GetMapping
    public List<FacilityReservationResponse> getAll() {
        return service.getAllReservations();
    }

    @GetMapping("/{id}")
    public FacilityReservationResponse getById(@PathVariable Long id) {
        return service.getReservationById(id);
    }

    @GetMapping("/citizen/{citizenId}")
    public List<FacilityReservationResponse> getByCitizen(
            @PathVariable String citizenId) {

        return service.getReservationsByCitizen(citizenId);
    }

    @GetMapping("/facility/{facilityId}")
    public List<FacilityReservationResponse> getByFacility(
            @PathVariable Long facilityId) {

        return service.getReservationsByFacility(facilityId);
    }

    @GetMapping("/status/{status}")
    public List<FacilityReservationResponse> getByStatus(
            @PathVariable ReservationStatus status) {

        return service.getReservationsByStatus(status);
    }

    @PatchMapping("/{id}/approve")
    public FacilityReservationResponse approve(@PathVariable Long id) {
        return service.approveReservation(id);
    }

    @PatchMapping("/{id}/reject")
    public FacilityReservationResponse reject(
            @PathVariable Long id,
            @Valid @RequestBody ReasonRequest request) {

        return service.rejectReservation(id, request.reason());
    }

    @PatchMapping("/{id}/cancel")
    public FacilityReservationResponse cancel(
            @PathVariable Long id,
            @Valid @RequestBody ReasonRequest request) {

        return service.cancelReservation(id, request.reason());
    }

    @PatchMapping("/{id}/complete")
    public FacilityReservationResponse complete(@PathVariable Long id) {
        return service.completeReservation(id);
    }
}