
package com.urbanpulse.smartplacesservice.dto.activity;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record CommunityActivityRequest(

        @NotNull
        @Positive
        Long facilityId,

        @NotBlank
        @Size(max = 255)
        String title,

        @Size(max = 2000)
        String description,

        @NotBlank
        @Size(max = 255)
        String organizerId,

        @NotNull
        @Future
        LocalDateTime startTime,

        @NotNull
        @Future
        LocalDateTime endTime,

        @NotNull
        @Positive
        Integer capacity,

        @Size(max = 2048)
        String imageUrl

) {}
