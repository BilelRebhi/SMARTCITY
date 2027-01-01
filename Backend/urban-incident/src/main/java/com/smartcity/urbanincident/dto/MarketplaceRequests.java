package com.smartcity.urbanincident.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

public final class MarketplaceRequests {

    private MarketplaceRequests() {
    }

    @Data
    @Schema(description = "Publish a maintenance service request (admin)")
    public static class CreateServiceRequest {
        @NotBlank(message = "title is required")
        private String title;
        private Long incidentId;
        @NotBlank(message = "specialty is required")
        @Schema(example = "ELECTRICAL", description = "ELECTRICAL | PLUMBING | ROADWORKS | LIGHTING | GENERAL")
        private String specialty;
        @Schema(example = "HIGH")
        private String priority;
        private String location;
        private String expectedIntervention;
        @Schema(example = "2000")
        private BigDecimal maxBudget;
        private String submissionDeadline; // ISO date-time
    }

    @Data
    @Schema(description = "Company submits a proposal")
    public static class CreateProposal {
        @NotBlank(message = "companyCode is required")
        private String companyCode;
        @Schema(example = "1650")
        private BigDecimal estimatedPrice;
        @Schema(example = "2", description = "estimated duration in days")
        private Integer estimatedDays;
        @Schema(example = "3")
        private Integer teamSize;
        private String method;
        private Boolean certified = Boolean.TRUE;
        private String documents;
    }
}
