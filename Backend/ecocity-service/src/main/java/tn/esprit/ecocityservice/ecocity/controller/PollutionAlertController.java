package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.entity.PollutionAlert;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.service.PollutionAlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class PollutionAlertController {

    private final PollutionAlertService alertService;

    @GetMapping
    public List<PollutionAlert> getAllAlerts() {
        return alertService.getAllAlerts();
    }

    @GetMapping("/{id}")
    public PollutionAlert getAlertById(@PathVariable Long id) {
        return alertService.getAlertById(id);
    }

    /** Body: {"status": "ACKNOWLEDGED"} or {"status": "RESOLVED"}. */
    @PutMapping("/{id}/status")
    public PollutionAlert updateAlertStatus(@PathVariable Long id, @RequestBody StatusRequest request) {
        return alertService.updateAlertStatus(id, request.status());
    }

    public record StatusRequest(AlertStatus status) {
    }
}
