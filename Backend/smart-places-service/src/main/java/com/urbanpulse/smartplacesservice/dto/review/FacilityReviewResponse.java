
package com.urbanpulse.smartplacesservice.dto.review;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;

public record FacilityReviewResponse(

        Long id,
        Long facilityId,
        String facilityName,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String citizenId,
        Integer rating,
        String comment,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {}
