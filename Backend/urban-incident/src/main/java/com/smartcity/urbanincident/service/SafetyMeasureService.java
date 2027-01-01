package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.SafetyMeasureRequest;
import com.smartcity.urbanincident.entity.SafetyMeasure;

import java.util.List;

/** Emergency Mitigation Manager: temporary protection while the permanent repair is pending. */
public interface SafetyMeasureService {

    SafetyMeasure create(Long incidentId, SafetyMeasureRequest request);

    List<SafetyMeasure> listByIncident(Long incidentId);

    SafetyMeasure updateStatus(Long id, String status);

    void delete(Long id);
}
