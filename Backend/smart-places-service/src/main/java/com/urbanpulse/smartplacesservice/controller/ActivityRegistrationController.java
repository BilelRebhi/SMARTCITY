package com.urbanpulse.smartplacesservice.controller;

import com.urbanpulse.smartplacesservice.dto.registration.*;
import com.urbanpulse.smartplacesservice.service.ActivityRegistrationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smartPlaces/registrations")
@RequiredArgsConstructor
public class ActivityRegistrationController {

    private final ActivityRegistrationService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ActivityRegistrationResponse register(
            @Valid @RequestBody ActivityRegistrationRequest request) {

        return service.register(request);
    }

    @GetMapping
    public List<ActivityRegistrationResponse> getAll() {
        return service.getAllRegistrations();
    }

    @GetMapping("/{id}")
    public ActivityRegistrationResponse getById(@PathVariable Long id) {
        return service.getRegistrationById(id);
    }

    @GetMapping("/citizen/{citizenId}")
    public List<ActivityRegistrationResponse> getByCitizen(
            @PathVariable String citizenId) {

        return service.getRegistrationsByCitizen(citizenId);
    }

    @GetMapping("/activity/{activityId}")
    public List<ActivityRegistrationResponse> getByActivity(
            @PathVariable Long activityId) {

        return service.getRegistrationsByActivity(activityId);
    }

    @PatchMapping("/{id}/cancel")
    public ActivityRegistrationResponse cancel(@PathVariable Long id) {
        return service.cancelRegistration(id);
    }

    @PatchMapping("/{id}/attendance")
    public ActivityRegistrationResponse attendance(
            @PathVariable Long id,
            @RequestParam boolean attended) {

        return service.markAttendance(id, attended);
    }

    @GetMapping("/activity/{activityId}/remaining")
    public long getRemainingPlaces(@PathVariable Long activityId) {
        return service.getRemainingPlaces(activityId);
    }
}