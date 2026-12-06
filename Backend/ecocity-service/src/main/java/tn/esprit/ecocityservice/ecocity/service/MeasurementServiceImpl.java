package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MeasurementServiceImpl implements MeasurementService {

    private final MeasurementRepository measurementRepository;
    private final MonitoringStationService stationService;
    private final PollutionAlertService alertService;

    @Override
    public List<Measurement> getAllMeasurements() {
        return measurementRepository.findAll();
    }

    @Override
    public Measurement getMeasurementById(Long id) {
        return measurementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Measurement not found: " + id));
    }

    /** Saves a reading, then raises an alert if it is over the active threshold. */
    @Override
    public Measurement recordMeasurement(Measurement measurement) {
        if (measurement.getStation() == null || measurement.getStation().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "station.id is required");
        }
        MonitoringStation station = stationService.getStationById(measurement.getStation().getId());
        measurement.setId(null);
        measurement.setStation(station);
        if (measurement.getRecordedAt() == null) {
            measurement.setRecordedAt(LocalDateTime.now());
        }
        if (!measurement.validate()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid value, unit or time");
        }
        Measurement saved = measurementRepository.save(measurement);
        alertService.checkMeasurement(saved);
        return saved;
    }
}
