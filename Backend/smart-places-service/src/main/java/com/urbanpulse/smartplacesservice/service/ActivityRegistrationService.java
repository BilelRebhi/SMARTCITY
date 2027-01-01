package com.urbanpulse.smartplacesservice.service;

import com.urbanpulse.smartplacesservice.dto.registration.*;

import java.util.List;

public interface ActivityRegistrationService {

    ActivityRegistrationResponse register(
            ActivityRegistrationRequest request);

    ActivityRegistrationResponse getRegistrationById(Long id);

    List<ActivityRegistrationResponse> getAllRegistrations();

    List<ActivityRegistrationResponse> getRegistrationsByCitizen(
            String citizenId);

    List<ActivityRegistrationResponse> getRegistrationsByActivity(
            Long activityId);

    ActivityRegistrationResponse cancelRegistration(Long id);

    ActivityRegistrationResponse markAttendance(Long id, boolean attended);

    long getRemainingPlaces(Long activityId);
}