
package com.urbanpulse.smartplacesservice.dto.slot;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record AvailabilitySlotRequest(

        @NotNull
        @Positive
        Long facilityId,

        @NotNull
        @Future
        LocalDateTime startTime,

        @NotNull
        @Future
        LocalDateTime endTime,

        @NotNull
        @Positive
        Integer maxReservations

) {}
