
package com.urbanpulse.smartplacesservice.dto.slot;

import com.urbanpulse.smartplacesservice.enums.SlotStatus;

import java.time.LocalDateTime;

public record AvailabilitySlotResponse(

        Long id,
        Long facilityId,
        String facilityName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        SlotStatus status,
        Integer maxReservations

) {}
