package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import tn.esprit.ecocityservice.ecocity.repository.MonitoringStationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MonitoringStationServiceImpl implements MonitoringStationService {

    private final MonitoringStationRepository stationRepository;
    private final MeasurementRepository measurementRepository;
    private final ZoneService zoneService;

    @Override
    public List<MonitoringStation> getAllStations() {
        return stationRepository.findAll();
    }

    @Override
    public MonitoringStation getStationById(Long id) {
        return stationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Station not found: " + id));
    }

    @Override
    public MonitoringStation createStation(MonitoringStation station) {
        if (stationRepository.existsByCodeIgnoreCase(station.getCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Station code already exists");
        }
        if (station.getZone() == null || station.getZone().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "zone.id is required");
        }
        station.setId(null);
        station.setZone(zoneService.getZoneById(station.getZone().getId()));
        return stationRepository.save(station);
    }

    @Override
    public MonitoringStation updateStation(Long id, MonitoringStation station) {
        MonitoringStation existing = getStationById(id);
        existing.setName(station.getName());
        existing.setLatitude(station.getLatitude());
        existing.setLongitude(station.getLongitude());
        if (station.getStatus() != null) {
            existing.setStatus(station.getStatus());
        }
        if (station.getSamplingIntervalSec() != null) {
            existing.setSamplingIntervalSec(station.getSamplingIntervalSec());
        }
        if (station.getZone() != null && station.getZone().getId() != null) {
            existing.setZone(zoneService.getZoneById(station.getZone().getId()));
        }
        return stationRepository.save(existing);
    }

    @Override
    public void deleteStation(Long id) {
        try {
            stationRepository.delete(getStationById(id));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Station still has measurements");
        }
    }

    @Override
    public List<Measurement> getStationMeasurements(Long id) {
        getStationById(id);
        return measurementRepository.findByStationIdOrderByRecordedAtDesc(id);
    }
}
