package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.ConfirmationRequest;
import com.smartcity.urbanincident.entity.ResolutionConfirmation;

import java.util.List;
import java.util.Optional;

public interface ResolutionConfirmationService {

    ResolutionConfirmation createConfirmation(ResolutionConfirmation confirmation);

    /** Citizen verifies (or disputes) a RESOLVED incident. Resolved -> VERIFIED, disputed -> back to IN_PROGRESS. */
    ResolutionConfirmation verify(ConfirmationRequest request);

    Optional<ResolutionConfirmation> getConfirmationById(Long id);

    Optional<ResolutionConfirmation> getConfirmationByIncident(Long incidentId);

    List<ResolutionConfirmation> getAllConfirmations();

    void deleteConfirmation(Long id);
}
