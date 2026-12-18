
package com.urbanpulse.smartplacesservice.dto.registration;

import jakarta.validation.constraints.*;

public record ActivityRegistrationRequest(

        @NotBlank
        @Size(max = 255)
        String citizenId,

        @NotNull
        @Positive
        Long activityId

) {}
