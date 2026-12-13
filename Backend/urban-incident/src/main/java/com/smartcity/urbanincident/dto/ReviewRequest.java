package com.smartcity.urbanincident.dto;

import com.smartcity.urbanincident.enums.IncidentCategory;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.enums.Severity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Municipality agent decision: ACCEPT or REJECT + category/priority/severity. */
@Data
@Schema(description = "Agent review decision")
public class ReviewRequest {

    @NotBlank(message = "Decision is required: ACCEPT or REJECT")
    @Schema(example = "ACCEPT", allowableValues = {"ACCEPT", "REJECT"})
    private String decision;

    @Schema(example = "ROAD_DAMAGE")
    private IncidentCategory category;

    @Schema(example = "HIGH", description = "Priority: LOW to CRITICAL")
    private Priority priority;

    @Schema(example = "MODERATE")
    private Severity severity;

    @Schema(example = "Duplicate of an already handled report", description = "Required when decision = REJECT")
    private String rejectionReason;

    @Schema(example = "Nadia Agent")
    private String reviewedBy;
}
