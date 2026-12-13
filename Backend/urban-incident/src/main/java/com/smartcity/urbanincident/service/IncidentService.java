package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.DashboardStats;
import com.smartcity.urbanincident.dto.IncidentRequest;
import com.smartcity.urbanincident.dto.IncidentResponse;
import com.smartcity.urbanincident.dto.ReviewRequest;
import com.smartcity.urbanincident.dto.TimelineEvent;
import com.smartcity.urbanincident.dto.TrafficConditionDTO;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.enums.IncidentStatus;

import java.util.List;
import java.util.Optional;

public interface IncidentService {

    Incident createIncident(Incident incident);

    IncidentResponse reportIncident(IncidentRequest request);

    IncidentResponse addPhotos(Long id, List<String> photoUrls);

    IncidentResponse reviewIncident(Long id, ReviewRequest request);

    Incident updateIncident(Long id, Incident incident);

    Optional<Incident> getIncidentById(Long id);

    IncidentResponse getIncidentResponse(Long id);

    List<Incident> getAllIncidents();

    List<IncidentResponse> getAllIncidentResponses();

    List<Incident> getIncidentsByCitizen(Long citizenId);

    List<IncidentResponse> getIncidentResponsesByCitizen(Long citizenId);

    List<Incident> getIncidentsByStatus(IncidentStatus status);

    List<IncidentResponse> getIncidentResponsesByStatus(IncidentStatus status);

    List<IncidentResponse> getAgentQueue();

    List<IncidentResponse> getAdminQueue();

    List<TimelineEvent> getTimeline(Long incidentId);

    DashboardStats getDashboardStats();

    void deleteIncident(Long id);

    Incident updateIncidentStatus(Long id, IncidentStatus status);

    List<TrafficConditionDTO> getTrafficConditions();
}
