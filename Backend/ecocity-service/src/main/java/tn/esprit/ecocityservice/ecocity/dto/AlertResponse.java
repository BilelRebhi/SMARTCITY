package tn.esprit.ecocityservice.ecocity.dto;

import tn.esprit.ecocityservice.ecocity.enums.AlertSeverity;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.ThresholdDirection;

import java.time.LocalDateTime;

/** Pollution alert returned by the API. */
public record AlertResponse(
        Long id,
        Indicator indicator,
        Double value,
        /** Limit breached when the alert was raised. */
        Double thresholdValue,
        /** ABOVE or BELOW, as set on the threshold when the alert was raised. */
        ThresholdDirection thresholdDirection,
        AlertSeverity severity,
        AlertStatus status,
        LocalDateTime triggeredAt,
        Long measurementId,
        Long thresholdId,
        Long stationId,
        Long zoneId
) {
}
