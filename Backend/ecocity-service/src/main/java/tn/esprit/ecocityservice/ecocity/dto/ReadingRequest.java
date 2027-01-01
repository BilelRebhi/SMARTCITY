package tn.esprit.ecocityservice.ecocity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDateTime;

/**
 * Data sent to record or update a reading (Measurement entity).
 * unit, recordedAt and quality are optional: they default to the indicator's unit, now, and VALID.
 */
public record ReadingRequest(

        @NotNull(message = "stationId is required")
        @Schema(example = "1")
        Long stationId,

        @NotNull(message = "indicator is required")
        @Schema(example = "PM10")
        Indicator indicator,

        @NotNull(message = "value is required")
        @PositiveOrZero(message = "value cannot be negative")
        @Schema(example = "72.5")
        Double value,

        @Schema(example = "µg/m³")
        String unit,

        @PastOrPresent(message = "recordedAt cannot be in the future")
        @Schema(example = "2027-01-01T10:15:00")
        LocalDateTime recordedAt,

        @Schema(example = "VALID")
        MeasurementQuality quality
) {
}
