package tn.esprit.ecocityservice.ecocity.dto;

import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Selects the zone, indicator, and period used to calculate an environmental report. */
public record EnvReportRequest(

        @NotNull(message = "zoneId is required")
        Long zoneId,

        @NotNull(message = "indicator is required")
        Indicator indicator,

        @NotNull(message = "periodStart is required")
        LocalDate periodStart,

        @NotNull(message = "periodEnd is required")
        LocalDate periodEnd
) {
}
