
package com.urbanpulse.smartplacesservice.dto.review;

import jakarta.validation.constraints.*;

public record FacilityReviewUpdateRequest(

        @NotNull
        @Min(1)
        @Max(5)
        Integer rating,

        @Size(max = 2000)
        String comment

) {}
