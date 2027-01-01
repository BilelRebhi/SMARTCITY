package tn.esprit.ecocityservice.ecocity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Data sent to create or update a zone.
 * boundary is optional and written in WKT, longitude first, for example:
 * "POLYGON((10.17 36.80, 10.20 36.80, 10.20 36.83, 10.17 36.83, 10.17 36.80))"
 */
public record ZoneRequest(

        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name must be at most 100 characters")
        @Schema(example = "Lac 2")
        String name,

        @Size(max = 100, message = "district must be at most 100 characters")
        @Schema(example = "Tunis North")
        String district,

        @Schema(example = "POLYGON((10.23 36.83, 10.25 36.83, 10.25 36.85, 10.23 36.85, 10.23 36.83))")
        String boundary
) {
}
