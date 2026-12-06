package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ThresholdServiceImpl implements ThresholdService {

    private final ThresholdRepository thresholdRepository;

    @Override
    public List<Threshold> getAllThresholds() {
        return thresholdRepository.findAll();
    }

    @Override
    public Threshold getThresholdById(Long id) {
        return thresholdRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Threshold not found: " + id));
    }

    @Override
    public Threshold createThreshold(Threshold threshold) {
        threshold.setId(null);
        return thresholdRepository.save(threshold);
    }

    @Override
    public Threshold updateThreshold(Long id, Threshold threshold) {
        Threshold existing = getThresholdById(id);
        existing.setIndicator(threshold.getIndicator());
        existing.setMaxValue(threshold.getMaxValue());
        existing.setUnit(threshold.getUnit());
        existing.setSeverity(threshold.getSeverity());
        if (threshold.getActive() != null) {
            existing.setActive(threshold.getActive());
        }
        return thresholdRepository.save(existing);
    }

    @Override
    public void deleteThreshold(Long id) {
        try {
            thresholdRepository.delete(getThresholdById(id));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Threshold is still used by alerts");
        }
    }
}
