package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.PollutionAlert;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;

import java.util.List;

public interface PollutionAlertService {
    List<PollutionAlert> getAllAlerts();
    PollutionAlert getAlertById(Long id);
    PollutionAlert updateAlertStatus(Long id, AlertStatus status);
    void checkMeasurement(Measurement measurement);
}
