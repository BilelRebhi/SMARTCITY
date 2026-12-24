
package com.urbanpulse.smartplacesservice.dto.facility;

import com.urbanpulse.smartplacesservice.enums.FacilityType;
import com.urbanpulse.smartplacesservice.enums.FacilityStatus;

import java.time.LocalDateTime;

public record PublicFacilityResponse(

        Long id,
        String name,
        FacilityType type,
        String description,
        String address,
        Integer capacity,
        String openingHours,
        FacilityStatus status,
        String managerId,
        Double latitude,
        Double longitude,
        String imageUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {}
