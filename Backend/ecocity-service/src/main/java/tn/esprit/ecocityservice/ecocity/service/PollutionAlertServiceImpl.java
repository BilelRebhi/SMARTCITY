package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.PollutionAlert;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.repository.PollutionAlertRepository;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PollutionAlertServiceImpl implements PollutionAlertService {

    private final PollutionAlertRepository alertRepository;
    private final ThresholdRepository thresholdRepository;

    @Override
    public List<PollutionAlert> getAllAlerts() {
        return alertRepository.findAll();
    }

    @Override
    public PollutionAlert getAlertById(Long id) {
        return alertRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alert not found: " + id));
    }

    /** OPEN -> ACKNOWLEDGED -> RESOLVED. */
    @Override
    public PollutionAlert updateAlertStatus(Long id, AlertStatus status) {
        PollutionAlert alert = getAlertById(id);
        boolean changed = switch (status) {
            case ACKNOWLEDGED -> alert.acknowledge();
            case RESOLVED -> alert.resolve();
            case OPEN -> false;
        };
        if (!changed) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot change alert from " + alert.getStatus() + " to " + status);
        }
        return alertRepository.save(alert);
    }

    /** Raises an alert if the reading is over the active threshold (one OPEN alert per station and indicator). */
    @Override
    public void checkMeasurement(Measurement measurement) {
        thresholdRepository.findByIndicatorAndActiveTrue(measurement.getIndicator())
                .filter(threshold -> measurement.getValue() > threshold.getMaxValue())
                .filter(threshold -> !alertRepository.existsByMeasurementStationIdAndIndicatorAndStatus(
                        measurement.getStation().getId(), measurement.getIndicator(), AlertStatus.OPEN))
                .ifPresent(threshold -> {
                    PollutionAlert alert = new PollutionAlert();
                    alert.setIndicator(measurement.getIndicator());
                    alert.setValue(measurement.getValue());
                    alert.setSeverity(threshold.getSeverity());
                    alert.setTriggeredAt(LocalDateTime.now());
                    alert.setMeasurement(measurement);
                    alert.setThreshold(threshold);
                    alertRepository.save(alert);
                });
    }
}
