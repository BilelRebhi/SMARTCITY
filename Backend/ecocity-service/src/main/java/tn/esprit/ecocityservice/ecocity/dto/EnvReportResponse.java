package tn.esprit.ecocityservice.ecocity.dto;

import tn.esprit.ecocityservice.ecocity.enums.Indicator;

import java.time.LocalDate;

/** Environmental report returned by the API. */
public record EnvReportResponse(
        Long id,
        Long zoneId,
        String zoneName,
        Indicator indicator,
        LocalDate periodStart,
        LocalDate periodEnd,
        Double avgValue,
        Double maxValue
) {
}
