package tn.esprit.ecocityservice.ecocity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Selects the zone, indicator, and period used to calculate an environmental report. */
public record EnvReportRequest(

        @NotNull(message = "zoneId is required")
        @Schema(example = "1")
        Long zoneId,

        @NotNull(message = "indicator is required")
        @Schema(example = "PM10")
        Indicator indicator,

        @NotNull(message = "periodStart is required")
        @Schema(example = "2026-12-01")
        LocalDate periodStart,

        @NotNull(message = "periodEnd is required")
        @Schema(example = "2026-12-31")
        LocalDate periodEnd
) {
}
