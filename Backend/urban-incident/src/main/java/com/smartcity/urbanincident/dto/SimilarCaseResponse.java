package com.smartcity.urbanincident.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** AI Case Memory: one similar already-resolved past case. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimilarCaseResponse {

    private Long incidentId;
    private String title;
    private String category;
    private String status;
    private int similarityPercent;
    private double distanceMeters;
    private long resolutionDays;
    private String resolutionMethod;
    private String lessonsLearned;
    private boolean recurringFailure;
}
