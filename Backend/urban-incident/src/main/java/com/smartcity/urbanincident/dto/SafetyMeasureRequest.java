package com.smartcity.urbanincident.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Temporary safety measure (created from the incident Safety tab)")
public class SafetyMeasureRequest {

    @NotBlank(message = "measureType is required")
    @Schema(example = "WARNING_SIGNS", description = "WARNING_SIGNS | TEMPORARY_BARRIERS | ACCESS_RESTRICTION | URGENT_INSPECTION | OTHER")
    private String measureType;

    @Schema(example = "Two warning signs placed around the pothole")
    private String description;

    @Schema(example = "Karim Trabelsi")
    private String responsible;

    @Schema(example = "2026-12-15T18:00:00")
    private String deadline;
}
