package com.smartcity.urbanincident.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Resolution verification by the citizen (business rule: "Resolution verification"). */
@Data
@Schema(description = "Resolution verification payload")
public class ConfirmationRequest {

    @NotNull(message = "incidentId is required")
    private Long incidentId;

    @NotNull(message = "isResolved is required")
    @Schema(example = "true")
    private Boolean isResolved;

    @Schema(example = "Perfect, the pothole is gone. Thank you!")
    private String feedback;

    @Schema(example = "Youssef Citizen")
    private String confirmedBy;

    @Schema(description = "Photos proving the repair (or that it is still broken) — upload via POST /api/media/upload")
    private java.util.List<String> photoUrls;
}
