package com.smartcity.urbanincident.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Photo-triage suggestion for the agent.
 * - suggestedCategory / suggestedSeverity : the winning recommendation only
 * - summary        : one human sentence explaining the winner
 * - confidencePercent / confidenceLabel : calibrated strength of the evidence
 * - textEvidence   : readable clues from the citizen's title/description (winning category only)
 * - imageEvidence  : readable clues measured on the uploaded photo pixels
 * - notes          : short caveats (e.g. external URL could not be analysed)
 * The agent always keeps the final say.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TriageResponse {

    private String suggestedCategory;
    private String suggestedSeverity;
    private int confidencePercent;
    private String confidenceLabel;
    private String summary;
    private List<String> textEvidence;
    private List<String> imageEvidence;
    private List<String> notes;
    /** Legacy flat list kept for API compatibility. */
    private List<String> reasons;
}
