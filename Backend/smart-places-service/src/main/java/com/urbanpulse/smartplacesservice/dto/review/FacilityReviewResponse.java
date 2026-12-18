
package com.urbanpulse.smartplacesservice.dto.review;

import java.time.LocalDateTime;

public record FacilityReviewResponse(

        Long id,
        Long facilityId,
        String facilityName,
        String citizenId,
        Integer rating,
        String comment,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {}
