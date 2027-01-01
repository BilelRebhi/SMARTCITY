package com.smartcity.urbanincident.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Digital Twin simulation scenario creation")
public class DigitalTwinRequest {

    @NotBlank(message = "name is required")
    @Schema(example = "Road closure — Incident #245")
    private String name;

    @Schema(example = "ROAD_CLOSURE", description = "ROAD_CLOSURE | MULTIPLE_REPAIRS | INFRASTRUCTURE_FAILURE | NEW_FACILITY | EMERGENCY_ACCESS | MAINTENANCE_PLANNING")
    private String actionType = "ROAD_CLOSURE";

    @Schema(example = "RD-025")
    private String assetCode;

    private Long incidentId;

    @Schema(example = "3")
    private Integer durationDays;
}
