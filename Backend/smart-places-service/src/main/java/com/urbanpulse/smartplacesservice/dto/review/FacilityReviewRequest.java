
package com.urbanpulse.smartplacesservice.dto.review;

import jakarta.validation.constraints.*;

public record FacilityReviewRequest(

        @NotNull
        @Positive
        Long facilityId,

        @NotBlank
        @Size(max = 255)
        String citizenId,

        @NotNull
        @Min(1)
        @Max(5)
        Integer rating,

        @Size(max = 2000)
        String comment

) {}
