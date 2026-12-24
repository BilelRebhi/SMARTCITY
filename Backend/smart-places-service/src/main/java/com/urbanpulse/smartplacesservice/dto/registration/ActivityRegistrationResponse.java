
package com.urbanpulse.smartplacesservice.dto.registration;

import com.urbanpulse.smartplacesservice.enums.RegistrationStatus;

import java.time.LocalDateTime;

public record ActivityRegistrationResponse(

        Long id,
        String citizenId,
        Long activityId,
        String activityTitle,
        Long facilityId,
        String facilityName,
        LocalDateTime activityStartTime,
        LocalDateTime activityEndTime,
        LocalDateTime registrationDate,
        RegistrationStatus status,
        LocalDateTime cancelledAt

) {}
