package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.DigitalTwinRequest;
import com.smartcity.urbanincident.dto.UrbanEventResponse;
import com.smartcity.urbanincident.entity.CityAsset;
import com.smartcity.urbanincident.entity.SimulationResult;
import com.smartcity.urbanincident.entity.SimulationScenario;

import java.util.List;
import java.util.Map;

/** Urban Digital Twin (Ariana pilot district) + Simulation Studio. */
public interface DigitalTwinService {

    List<CityAsset> listAssets();

    CityAsset getAsset(Long id);

    SimulationScenario createScenario(DigitalTwinRequest request);

    List<SimulationScenario> listScenarios();

    /** Deterministic what-if analysis — never invents consequences, computes them from assets/incidents/work orders. */
    SimulationResult runSimulation(Long scenarioId);

    SimulationScenario approveScenario(Long scenarioId);

    SimulationScenario discardScenario(Long scenarioId);

    /** Before/After payload for the twin viewer. */
    Map<String, Object> compare(Long scenarioId);

    /** Assets + incidents merged for the 3D/coordinate views. */
    List<Map<String, Object>> cityPulse();
}
