package com.smartcity.urbanincident.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Schema(description = "Repair scheduling payload (admin)")
public class ScheduleRequest {

    @Schema(example = "2026-12-20")
    private LocalDate plannedDate;

    @Schema(example = "08:00")
    private LocalTime startTime;

    @Schema(example = "180", description = "Estimated duration in minutes")
    private Integer estimatedDuration;
}
