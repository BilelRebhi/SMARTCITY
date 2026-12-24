
package com.urbanpulse.smartplacesservice.dto.facility;

import com.urbanpulse.smartplacesservice.enums.FacilityType;
import jakarta.validation.constraints.*;

public record PublicFacilityRequest(

        @NotBlank
        @Size(max = 255)
        String name,

        @NotNull
        FacilityType type,

        @Size(max = 2000)
        String description,

        @NotBlank
        @Size(max = 255)
        String address,

        @NotNull
        @Positive
        Integer capacity,

        @Size(max = 255)
        String openingHours,

        @Size(max = 255)
        String managerId,

        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        Double latitude,

        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        Double longitude,

        @Size(max = 2048)
        String imageUrl

) {}
