package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.dto.AlertRequest;
import tn.esprit.ecocityservice.ecocity.dto.AlertResponse;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;

import java.util.List;

public interface PollutionAlertService {

    /** Alerts with one of the given statuses (all statuses when none is given), optionally in one zone. */
    List<AlertResponse> findAll(List<AlertStatus> statuses, Long zoneId);

    AlertResponse findById(Long id);

    AlertResponse create(AlertRequest request);

    AlertResponse updateStatus(Long id, AlertStatus status);

    void delete(Long id);
}
