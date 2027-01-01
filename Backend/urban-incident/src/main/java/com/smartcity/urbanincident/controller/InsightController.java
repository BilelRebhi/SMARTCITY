package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.GuidedQuestion;
import com.smartcity.urbanincident.dto.SimilarCaseResponse;
import com.smartcity.urbanincident.entity.IncidentEvidence;
import com.smartcity.urbanincident.service.CaseMemoryService;
import com.smartcity.urbanincident.service.EvidenceService;
import com.smartcity.urbanincident.service.GuidedReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** AI Case Memory + Digital Evidence + AI Guided Reporting endpoints. */
@RestController
@RequiredArgsConstructor
@Tag(name = "AI Insights", description = "Similar past cases, evidence integrity, guided reporting questions")
public class InsightController {

    private final CaseMemoryService caseMemoryService;
    private final EvidenceService evidenceService;
    private final GuidedReportService guidedReportService;

    @GetMapping("/api/incidents/{id}/similar-cases")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT', 'TECHNICAL_TEAM')")
    @Operation(summary = "AI Case Memory: similar already-resolved incidents with resolution summary")
    public ResponseEntity<List<SimilarCaseResponse>> similarCases(@PathVariable Long id) {
        return ResponseEntity.ok(caseMemoryService.findSimilar(id));
    }

    @GetMapping("/api/incidents/{id}/evidence")
    @Operation(summary = "Evidence integrity of an incident's photos (hashes, duplicate/similar flags)")
    public ResponseEntity<List<IncidentEvidence>> evidence(@PathVariable Long id) {
        return ResponseEntity.ok(evidenceService.listByIncident(id));
    }

    @GetMapping("/api/report-assistant/questions")
    @Operation(summary = "AI Guided Reporting: adaptive questions for a category")
    public ResponseEntity<List<GuidedQuestion>> guidedQuestions(@RequestParam String category) {
        return ResponseEntity.ok(guidedReportService.questionsFor(category));
    }
}
