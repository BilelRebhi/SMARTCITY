package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.ConfirmationRequest;
import com.smartcity.urbanincident.entity.ResolutionConfirmation;

import java.util.List;
import java.util.Optional;

public interface ResolutionConfirmationService {

    ResolutionConfirmation createConfirmation(ResolutionConfirmation confirmation);

    /** Citizen verifies (or disputes) a RESOLVED incident. Fixed -> CLOSED, still broken -> REOPENED (follow-up work order). */
    ResolutionConfirmation verify(ConfirmationRequest request);

    /** Auto-verify RESOLVED incidents whose citizen did not answer within 5 days. Returns how many were closed. */
    int autoVerifyStaleResolutions();

    Optional<ResolutionConfirmation> getConfirmationById(Long id);

    Optional<ResolutionConfirmation> getConfirmationByIncident(Long incidentId);

    List<ResolutionConfirmation> getAllConfirmations();

    void deleteConfirmation(Long id);
}
