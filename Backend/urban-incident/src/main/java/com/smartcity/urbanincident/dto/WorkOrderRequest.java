package com.smartcity.urbanincident.dto;

import com.smartcity.urbanincident.enums.Priority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

/** Admin payload: create (and optionally schedule/assign) the single work order of an incident. */
@Data
@Schema(description = "Work order creation / scheduling payload")
public class WorkOrderRequest {

    @NotNull(message = "incidentId is required")
    private Long incidentId;

    @NotBlank(message = "Title is required")
    @Schema(example = "Repair road surface - Av. Bourguiba")
    private String title;

    @Schema(example = "Excavate, refill and asphalt the damaged area")
    private String description;

    @Schema(example = "HIGH")
    private Priority priority;

    @Schema(example = "2026-12-20")
    private LocalDate plannedDate;

    @Schema(example = "08:00")
    private LocalTime startTime;

    @Schema(example = "180", description = "Estimated duration in minutes")
    private Integer estimatedDuration;

    @Schema(example = "1", description = "Optional: assign a technician right away")
    private Long technicianId;

    @Schema(description = "Nearby ACCEPTED incidents grouped into the same visit (one work order, several incidents)")
    private java.util.List<Long> additionalIncidentIds;
}
