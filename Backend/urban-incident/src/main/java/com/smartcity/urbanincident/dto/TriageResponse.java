package com.smartcity.urbanincident.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Photo-triage suggestion for the agent (heuristic over the uploaded photo
 * file names + title/description keywords). The agent always keeps the final say.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TriageResponse {

    private String suggestedCategory;
    private String suggestedSeverity;
    private int confidencePercent;
    private List<String> reasons;
}
