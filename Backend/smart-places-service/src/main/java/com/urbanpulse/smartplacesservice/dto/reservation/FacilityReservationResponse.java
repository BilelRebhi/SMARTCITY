
package com.urbanpulse.smartplacesservice.dto.reservation;

import com.urbanpulse.smartplacesservice.enums.ReservationStatus;

import java.time.LocalDateTime;

public record FacilityReservationResponse(

        Long id,
        String citizenId,
        Long slotId,
        Long facilityId,
        String facilityName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        LocalDateTime reservationDate,
        ReservationStatus status,
        Integer numberOfParticipants,
        String cancellationReason,
        String rejectionReason,
        LocalDateTime cancelledAt,
        LocalDateTime createdAt

) {}
