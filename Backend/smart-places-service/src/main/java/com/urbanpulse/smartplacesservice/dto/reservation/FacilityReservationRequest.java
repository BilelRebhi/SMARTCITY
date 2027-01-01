
package com.urbanpulse.smartplacesservice.dto.reservation;

import jakarta.validation.constraints.*;

public record FacilityReservationRequest(

        @Size(max = 255)
        String citizenId,

        @NotNull
        @Positive
        Long slotId,

        @NotNull
        @Positive
        Integer numberOfParticipants

) {}
