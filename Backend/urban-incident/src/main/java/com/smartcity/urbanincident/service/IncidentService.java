package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.DashboardStats;
import com.smartcity.urbanincident.dto.IncidentRequest;
import com.smartcity.urbanincident.dto.IncidentResponse;
import com.smartcity.urbanincident.dto.ReviewRequest;
import com.smartcity.urbanincident.dto.TimelineEvent;
import com.smartcity.urbanincident.dto.TrafficConditionDTO;
import com.smartcity.urbanincident.dto.TriageResponse;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.enums.IncidentCategory;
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

    /** Citizen taps "I see it too" on a nearby-duplicate warning instead of creating a new report. */
    IncidentResponse supportIncident(Long id);

    /** Citizen flags an existing report as dangerous ("Someone could get hurt"). */
    IncidentResponse markDanger(Long id);

    /** Active incidents within radiusMeters of a point (optionally same category), sorted by distance. */
    List<IncidentResponse> getNearbyIncidents(double latitude, double longitude, IncidentCategory category, double radiusMeters);

    /** Older incidents at (about) the same place with the same category — recurrence history for the responsible. */
    List<IncidentResponse> getIncidentHistory(Long id);

    /** Photo-triage suggestion (category + severity) for the agent — heuristic, agent keeps the final say. */
    TriageResponse triageIncident(Long id);
}
