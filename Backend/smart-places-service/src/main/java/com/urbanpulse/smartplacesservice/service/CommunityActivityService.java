package com.urbanpulse.smartplacesservice.service;

import com.urbanpulse.smartplacesservice.dto.activity.*;
import com.urbanpulse.smartplacesservice.enums.ActivityStatus;

import java.util.List;

public interface CommunityActivityService {

    CommunityActivityResponse createActivity(
            CommunityActivityRequest request);

    CommunityActivityResponse updateActivity(Long id, CommunityActivityRequest request);

    CommunityActivityResponse getActivityById(Long id);

    List<CommunityActivityResponse> getAllActivities();

    List<CommunityActivityResponse> getActivitiesByFacility(Long facilityId);

    List<CommunityActivityResponse> getActivitiesByOrganizer(String organizerId);

    List<CommunityActivityResponse> getUpcomingActivities();

    List<CommunityActivityResponse> searchActivities(String title);

    CommunityActivityResponse updateStatus(Long id, ActivityStatus status);
}