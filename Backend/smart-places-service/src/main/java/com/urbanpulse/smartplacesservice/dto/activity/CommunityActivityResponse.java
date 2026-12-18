
package com.urbanpulse.smartplacesservice.dto.activity;

import com.urbanpulse.smartplacesservice.enums.ActivityStatus;

import java.time.LocalDateTime;

public record CommunityActivityResponse(

        Long id,
        Long facilityId,
        String facilityName,
        String title,
        String description,
        String organizerId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Integer capacity,
        long registeredParticipants,
        long remainingPlaces,
        ActivityStatus status,
        String imageUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {}
