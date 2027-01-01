package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.DigitalTwinRequest;
import com.smartcity.urbanincident.entity.CityAsset;
import com.smartcity.urbanincident.entity.SimulationResult;
import com.smartcity.urbanincident.entity.SimulationScenario;
import com.smartcity.urbanincident.entity.WorkOrder;
import com.smartcity.urbanincident.enums.WorkOrderStatus;
import com.smartcity.urbanincident.exception.BusinessException;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.CityAssetRepository;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.SimulationResultRepository;
import com.smartcity.urbanincident.repository.SimulationScenarioRepository;
import com.smartcity.urbanincident.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Urban Digital Twin — Ariana pilot district.
 * Simulation consequences are computed deterministically from the asset graph
 * and real incidents/work orders — never invented by a model.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class DigitalTwinServiceImpl implements DigitalTwinService {

    private final CityAssetRepository assetRepository;
    private final SimulationScenarioRepository scenarioRepository;
    private final SimulationResultRepository resultRepository;
    private final IncidentRepository incidentRepository;
    private final WorkOrderRepository workOrderRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CityAsset> listAssets() {
        return assetRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public CityAsset getAsset(Long id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("City asset not found with id: " + id));
    }

    @Override
    public SimulationScenario createScenario(DigitalTwinRequest request) {
        SimulationScenario scenario = new SimulationScenario();
        scenario.setName(request.getName());
        scenario.setActionType(request.getActionType() == null ? "ROAD_CLOSURE" : request.getActionType().trim().toUpperCase(Locale.ROOT));
        if (request.getIncidentId() != null) {
            scenario.setIncidentId(request.getIncidentId());
        }
        if (request.getAssetCode() != null && !request.getAssetCode().isBlank()) {
            CityAsset asset = assetRepository.findByCode(request.getAssetCode().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("City asset not found with code: " + request.getAssetCode()));
            scenario.setAssetId(asset.getId());
        } else if (request.getIncidentId() != null) {
            // Attach to the nearest road asset to the incident.
            var incident = incidentRepository.findById(request.getIncidentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + request.getIncidentId()));
            if (incident.getLatitude() != null && incident.getLongitude() != null) {
                assetRepository.findByType("ROAD").stream()
                        .min(Comparator.comparingDouble(a -> IncidentServiceImpl.distanceMeters(
                                incident.getLatitude(), incident.getLongitude(), a.getLatitude(), a.getLongitude())))
                        .ifPresent(a -> scenario.setAssetId(a.getId()));
            }
        }
        int days = request.getDurationDays() == null || request.getDurationDays() < 1 ? 1 : request.getDurationDays();
        scenario.setDurationDays(days);
        scenario.setStartDate(LocalDateTime.now().plusDays(1));
        scenario.setEndDate(scenario.getStartDate().plusDays(days));
        scenario.setStatus("DRAFT");
        return scenarioRepository.save(scenario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SimulationScenario> listScenarios() {
        return scenarioRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public SimulationResult runSimulation(Long scenarioId) {
        SimulationScenario scenario = scenarioRepository.findById(scenarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation scenario not found with id: " + scenarioId));
        CityAsset target = scenario.getAssetId() == null ? null : getAsset(scenario.getAssetId());

        SimulationResult result = resultRepository.findByScenarioId(scenarioId).orElseGet(SimulationResult::new);
        result.setScenarioId(scenarioId);

        if (target == null) {
            result.setAlternativeRouteCount(0);
            result.setNearbyFacilityCount(0);
            result.setAffectedWorkOrders(0);
            result.setNearbyIncidents(0);
            result.setSummary("No target asset selected — pick a road or facility first.");
            result.setSuggestions(new ArrayList<>(List.of("Select an asset (e.g. RD-025) to run the analysis.")));
            scenario.setStatus("COMPLETED");
            scenarioRepository.save(scenario);
            return resultRepository.save(result);
        }

        // Alternatives: other roads within 600 m (deterministic geography, no invented data).
        List<CityAsset> alternatives = assetRepository.findByType("ROAD").stream()
                .filter(a -> !a.getId().equals(target.getId()))
                .filter(a -> IncidentServiceImpl.distanceMeters(target.getLatitude(), target.getLongitude(), a.getLatitude(), a.getLongitude()) <= 600)
                .sorted(Comparator.comparingDouble(a -> IncidentServiceImpl.distanceMeters(target.getLatitude(), target.getLongitude(), a.getLatitude(), a.getLongitude())))
                .toList();
        // Facilities: schools/hospitals/buildings within 700 m.
        List<CityAsset> facilities = assetRepository.findAll().stream()
                .filter(a -> List.of("SCHOOL", "HOSPITAL", "BUILDING").contains(a.getType()))
                .filter(a -> IncidentServiceImpl.distanceMeters(target.getLatitude(), target.getLongitude(), a.getLatitude(), a.getLongitude()) <= 700)
                .toList();
        // Nearby active incidents.
        long nearbyIncidents = incidentRepository.findAll().stream()
                .filter(i -> i.getLatitude() != null && i.getLongitude() != null)
                .filter(i -> IncidentServiceImpl.distanceMeters(target.getLatitude(), target.getLongitude(), i.getLatitude(), i.getLongitude()) <= 700)
                .filter(i -> !"CLOSED".equals(i.getStatus().name()) && !"CANCELLED".equals(i.getStatus().name()))
                .count();
        // Work orders overlapping the scenario window & zone.
        long affected = workOrderRepository.findAll().stream()
                .filter(w -> w.getStatus() != WorkOrderStatus.CANCELLED && w.getStatus() != WorkOrderStatus.COMPLETED)
                .filter(w -> w.getPlannedDate() != null && scenario.getStartDate() != null && scenario.getEndDate() != null)
                .filter(w -> !w.getPlannedDate().isBefore(scenario.getStartDate().toLocalDate())
                        && !w.getPlannedDate().isAfter(scenario.getEndDate().toLocalDate()))
                .filter(w -> w.getIncident() != null && w.getIncident().getLatitude() != null
                        && IncidentServiceImpl.distanceMeters(target.getLatitude(), target.getLongitude(),
                                w.getIncident().getLatitude(), w.getIncident().getLongitude()) <= 1000)
                .count();

        result.setAlternativeRouteCount(alternatives.size());
        result.setNearbyFacilityCount(facilities.size());
        result.setAffectedWorkOrders((int) affected);
        result.setNearbyIncidents((int) nearbyIncidents);
        result.setAlternativeAssetCodes(alternatives.stream().map(CityAsset::getCode).toList());

        List<String> suggestions = new ArrayList<>();
        if (!alternatives.isEmpty()) {
            suggestions.add("Use " + alternatives.get(0).getCode() + " (" + alternatives.get(0).getName() + ") as the alternative route.");
        }
        if (affected > 0) {
            suggestions.add("Reschedule or coordinate the " + affected + " overlapping work order(s) in this zone.");
        }
        if (!facilities.isEmpty()) {
            suggestions.add("Notify the " + facilities.size() + " nearby public facilitie(s) about access changes.");
        }
        if (nearbyIncidents > 0) {
            suggestions.add(nearbyIncidents + " active incident(s) nearby — consider a coordinated inspection.");
        }
        if (suggestions.isEmpty()) {
            suggestions.add("No significant impact detected in the pilot data.");
        }
        result.setSuggestions(suggestions);
        result.setSummary("Closing/impacting " + target.getCode() + " (" + target.getName() + ") for "
                + scenario.getDurationDays() + " day(s): " + alternatives.size() + " alternative road(s) within 600 m, "
                + facilities.size() + " nearby facilitie(s), " + affected + " overlapping work order(s), "
                + nearbyIncidents + " nearby active incident(s).");

        SimulationResult saved = resultRepository.save(result);
        scenario.setStatus("COMPLETED");
        scenarioRepository.save(scenario);
        return saved;
    }

    @Override
    public SimulationScenario approveScenario(Long scenarioId) {
        SimulationScenario scenario = scenarioRepository.findById(scenarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation scenario not found with id: " + scenarioId));
        if (!"COMPLETED".equals(scenario.getStatus())) {
            throw new BusinessException("Run the simulation before approving it.");
        }
        // Approval does NOT close anything real: it records the municipal decision.
        // The real closure still goes through the normal work-order process.
        scenario.setStatus("APPROVED");
        return scenarioRepository.save(scenario);
    }

    @Override
    public SimulationScenario discardScenario(Long scenarioId) {
        SimulationScenario scenario = scenarioRepository.findById(scenarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation scenario not found with id: " + scenarioId));
        scenario.setStatus("DISCARDED");
        return scenarioRepository.save(scenario);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> compare(Long scenarioId) {
        SimulationScenario scenario = scenarioRepository.findById(scenarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation scenario not found with id: " + scenarioId));
        SimulationResult result = resultRepository.findByScenarioId(scenarioId).orElse(null);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenario", scenario);
        out.put("result", result);
        out.put("before", assetsByState("OPERATIONAL"));
        out.put("after", afterState(scenario));
        return out;
    }

    private List<Map<String, Object>> assetsByState(String status) {
        return assetRepository.findAll().stream()
                .map(a -> assetState(a, status.equals(a.getStatus()) ? "OPEN" : a.getStatus()))
                .toList();
    }

    private List<Map<String, Object>> afterState(SimulationScenario scenario) {
        return assetRepository.findAll().stream().map(a -> {
            String state = a.getStatus();
            if (scenario.getAssetId() != null && scenario.getAssetId().equals(a.getId())) {
                state = "CLOSED";
            }
            return assetState(a, state);
        }).toList();
    }

    private Map<String, Object> assetState(CityAsset a, String state) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("code", a.getCode());
        m.put("name", a.getName());
        m.put("type", a.getType());
        m.put("district", a.getDistrict());
        m.put("latitude", a.getLatitude());
        m.put("longitude", a.getLongitude());
        m.put("state", state);
        return m;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> cityPulse() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (CityAsset a : assetRepository.findAll()) {
            Map<String, Object> m = assetState(a, a.getStatus());
            m.put("kind", "ASSET");
            out.add(m);
        }
        for (var incident : incidentRepository.findAll()) {
            if (incident.getLatitude() == null || incident.getLongitude() == null) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", incident.getId());
            m.put("code", "INC-" + incident.getId());
            m.put("name", incident.getTitle());
            m.put("type", "INCIDENT");
            m.put("kind", "INCIDENT");
            m.put("status", incident.getStatus().name());
            m.put("latitude", incident.getLatitude());
            m.put("longitude", incident.getLongitude());
            m.put("district", incident.getAddress());
            out.add(m);
        }
        for (WorkOrder w : workOrderRepository.findAll()) {
            if (w.getIncident() == null || w.getIncident().getLatitude() == null) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", w.getId());
            m.put("code", "WO-" + w.getId());
            m.put("name", w.getTitle());
            m.put("type", "WORK_ORDER");
            m.put("kind", "WORK_ORDER");
            m.put("status", w.getStatus().name());
            m.put("latitude", w.getIncident().getLatitude());
            m.put("longitude", w.getIncident().getLongitude());
            out.add(m);
        }
        return out;
    }
}
