package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;

import java.util.List;

public interface MeasurementService {
    List<Measurement> getAllMeasurements();
    Measurement getMeasurementById(Long id);
    Measurement recordMeasurement(Measurement measurement);
}
