package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;

import java.util.List;

public interface MonitoringStationService {
    List<MonitoringStation> getAllStations();
    MonitoringStation getStationById(Long id);
    MonitoringStation createStation(MonitoringStation station);
    MonitoringStation updateStation(Long id, MonitoringStation station);
    void deleteStation(Long id);
    List<Measurement> getStationMeasurements(Long id);
}
