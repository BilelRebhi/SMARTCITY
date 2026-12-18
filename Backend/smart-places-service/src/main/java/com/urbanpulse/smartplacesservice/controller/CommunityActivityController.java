package com.urbanpulse.smartplacesservice.controller;

import com.urbanpulse.smartplacesservice.dto.activity.*;
import com.urbanpulse.smartplacesservice.enums.ActivityStatus;
import com.urbanpulse.smartplacesservice.service.CommunityActivityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smartPlaces/activities")
@RequiredArgsConstructor
public class CommunityActivityController {

    private final CommunityActivityService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommunityActivityResponse create(
            @Valid @RequestBody CommunityActivityRequest request) {

        return service.createActivity(request);
    }

    @GetMapping
    public List<CommunityActivityResponse> getAll() {
        return service.getAllActivities();
    }

    @GetMapping("/{id}")
    public CommunityActivityResponse getById(@PathVariable Long id) {
        return service.getActivityById(id);
    }

    @GetMapping("/facility/{facilityId}")
    public List<CommunityActivityResponse> getByFacility(
            @PathVariable Long facilityId) {

        return service.getActivitiesByFacility(facilityId);
    }

    @GetMapping("/organizer/{organizerId}")
    public List<CommunityActivityResponse> getByOrganizer(
            @PathVariable String organizerId) {

        return service.getActivitiesByOrganizer(organizerId);
    }

    @GetMapping("/upcoming")
    public List<CommunityActivityResponse> getUpcoming() {
        return service.getUpcomingActivities();
    }

    @GetMapping("/search")
    public List<CommunityActivityResponse> search(
            @RequestParam String title) {

        return service.searchActivities(title);
    }

    @PatchMapping("/{id}/status")
    public CommunityActivityResponse updateStatus(
            @PathVariable Long id,
            @RequestParam ActivityStatus status) {

        return service.updateStatus(id, status);
    }
}