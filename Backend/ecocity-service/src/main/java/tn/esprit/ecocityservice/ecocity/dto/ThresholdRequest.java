package tn.esprit.ecocityservice.ecocity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.ecocityservice.ecocity.enums.AlertSeverity;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.ThresholdDirection;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Data sent to create or update a threshold. unit defaults to the indicator's unit, active defaults to true. */
public record ThresholdRequest(

        @NotNull(message = "indicator is required")
        @Schema(example = "PM10")
        Indicator indicator,

        @NotNull(message = "maxValue is required")
        @Positive(message = "maxValue must be greater than 0")
        @Schema(example = "50")
        Double maxValue,

        @Schema(example = "µg/m³")
        String unit,

        @NotNull(message = "severity is required")
        @Schema(example = "HIGH")
        AlertSeverity severity,

        @Schema(example = "ABOVE")
        ThresholdDirection direction,

        @Schema(example = "true")
        Boolean active
) {
}
