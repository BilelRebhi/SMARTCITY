package com.urbanpulse.smartplacesservice.controller;

import com.urbanpulse.smartplacesservice.dto.slot.*;
import com.urbanpulse.smartplacesservice.enums.SlotStatus;
import com.urbanpulse.smartplacesservice.service.AvailabilitySlotService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smartPlaces/slots")
@RequiredArgsConstructor
public class AvailabilitySlotController {

    private final AvailabilitySlotService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AvailabilitySlotResponse create(
            @Valid @RequestBody AvailabilitySlotRequest request) {

        return service.createSlot(request);
    }

    @GetMapping
    public List<AvailabilitySlotResponse> getAll() {
        return service.getAllSlots();
    }

    @GetMapping("/{id}")
    public AvailabilitySlotResponse getById(@PathVariable Long id) {
        return service.getSlotById(id);
    }

    @GetMapping("/facility/{facilityId}")
    public List<AvailabilitySlotResponse> getByFacility(
            @PathVariable Long facilityId) {

        return service.getSlotsByFacility(facilityId);
    }

    @GetMapping("/facility/{facilityId}/available")
    public List<AvailabilitySlotResponse> getAvailable(
            @PathVariable Long facilityId) {

        return service.getAvailableSlots(facilityId);
    }

    @PatchMapping("/{id}/status")
    public AvailabilitySlotResponse updateStatus(
            @PathVariable Long id,
            @RequestParam SlotStatus status) {

        return service.updateStatus(id, status);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteSlot(id);
    }
}