package tn.esprit.ecocityservice.ecocity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.ecocityservice.ecocity.enums.StationStatus;
import jakarta.validation.constraints.*;

/** Data sent to create or update a monitoring station. status and samplingIntervalSec are optional. */
public record StationRequest(

        @NotBlank(message = "code is required")
        @Size(max = 30, message = "code must be at most 30 characters")
        @Schema(example = "LAC2-01")
        String code,

        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name must be at most 100 characters")
        @Schema(example = "Lac 2 park station")
        String name,

        @NotNull(message = "latitude is required")
        @DecimalMin(value = "-90.0", message = "latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "latitude must be between -90 and 90")
        @Schema(example = "36.838")
        Double latitude,

        @NotNull(message = "longitude is required")
        @DecimalMin(value = "-180.0", message = "longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "longitude must be between -180 and 180")
        @Schema(example = "10.24")
        Double longitude,

        @Schema(example = "ACTIVE")
        StationStatus status,

        @Positive(message = "samplingIntervalSec must be greater than 0")
        @Schema(example = "10")
        Integer samplingIntervalSec,

        @NotNull(message = "zoneId is required")
        @Schema(example = "1")
        Long zoneId
) {
}
