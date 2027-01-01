package tn.esprit.ecocityservice.ecocity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;

import java.time.LocalDate;
import java.util.List;

/** Side-by-side statistics of one indicator in several zones, over the same period (valid readings only). */
public record ZoneComparisonResponse(
        @Schema(example = "PM10") Indicator indicator,
        @Schema(example = "µg/m³") String unit,
        @Schema(example = "2026-12-26") LocalDate from,
        @Schema(example = "2027-01-01") LocalDate to,
        List<ZoneStatistics> zones
) {

    /** Statistics of one zone. The values are null when the zone has no valid reading in the period. */
    public record ZoneStatistics(
            @Schema(example = "1") Long zoneId,
            @Schema(example = "Lac 2") String zoneName,
            @Schema(example = "38.4") Double average,
            @Schema(example = "57.5") Double max,
            @Schema(example = "41.2") Double latest,
            @Schema(example = "120") long readingCount,
            @Schema(example = "1") long openAlerts
    ) {
    }
}
