package com.smartcity.urbanincident.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** Technician progress update. progressPercent = 100 + a result = repair finished (incident -> RESOLVED). */
@Data
@Schema(description = "Technician progress / result payload")
public class ProgressRequest {

    @NotNull(message = "progressPercent is required (0-100)")
    @Min(0) @Max(100)
    @Schema(example = "60")
    private Integer progressPercent;

    @Schema(example = "Asphalt removed, base compacted")
    private String workDescription;

    @Schema(example = "Surface rebuilt and reopened to traffic", description = "Final result, required to complete at 100%")
    private String result;

    private List<String> resultPhotoUrls;
}
