
package com.urbanpulse.smartplacesservice.dto.review;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record FacilityReviewRequest(

        @NotNull
        @Positive
        Long facilityId,

        @Size(max = 255)
        String citizenId,

        @NotNull
        @Min(1)
        @Max(5)
        @Digits(integer = 1, fraction = 0)
        BigDecimal rating,

        @Size(max = 2000)
        String comment

) {}
