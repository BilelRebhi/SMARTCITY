package tn.esprit.ecocityservice.ecocity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Data sent to raise an alert manually.
 * indicator, value and severity are copied from the reading and the threshold.
 */
public record AlertRequest(

        @NotNull(message = "measurementId is required")
        @Schema(example = "1")
        Long measurementId,

        @NotNull(message = "thresholdId is required")
        @Schema(example = "1")
        Long thresholdId
) {
}
