package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Threshold;

import java.util.List;

public interface ThresholdService {
    List<Threshold> getAllThresholds();
    Threshold getThresholdById(Long id);
    Threshold createThreshold(Threshold threshold);
    Threshold updateThreshold(Long id, Threshold threshold);
    void deleteThreshold(Long id);
}
