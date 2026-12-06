package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.service.ThresholdService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/thresholds")
@RequiredArgsConstructor
public class ThresholdController {

    private final ThresholdService thresholdService;

    @GetMapping
    public List<Threshold> getAllThresholds() {
        return thresholdService.getAllThresholds();
    }

    @GetMapping("/{id}")
    public Threshold getThresholdById(@PathVariable Long id) {
        return thresholdService.getThresholdById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Threshold createThreshold(@RequestBody Threshold threshold) {
        return thresholdService.createThreshold(threshold);
    }

    @PutMapping("/{id}")
    public Threshold updateThreshold(@PathVariable Long id, @RequestBody Threshold threshold) {
        return thresholdService.updateThreshold(id, threshold);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteThreshold(@PathVariable Long id) {
        thresholdService.deleteThreshold(id);
    }
}
