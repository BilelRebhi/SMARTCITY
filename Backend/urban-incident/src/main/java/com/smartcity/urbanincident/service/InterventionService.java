package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.InterventionResponse;
import com.smartcity.urbanincident.dto.ProgressRequest;

import java.util.List;

public interface InterventionService {

    InterventionResponse startIntervention(Long workOrderId);

    InterventionResponse updateProgress(Long interventionId, ProgressRequest request);

    InterventionResponse completeIntervention(Long interventionId, ProgressRequest request);

    InterventionResponse addResultPhotos(Long interventionId, List<String> photoUrls);

    InterventionResponse getInterventionById(Long id);

    InterventionResponse getInterventionByWorkOrder(Long workOrderId);

    List<InterventionResponse> getInterventionsByTechnician(Long technicianId);

    List<InterventionResponse> getAllInterventions();

    void deleteIntervention(Long id);
}
