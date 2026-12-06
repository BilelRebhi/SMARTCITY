package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.entity.EnvReport;
import tn.esprit.ecocityservice.ecocity.service.EnvReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class EnvReportController {

    private final EnvReportService reportService;

    @GetMapping
    public List<EnvReport> getAllReports() {
        return reportService.getAllReports();
    }

    @GetMapping("/{id}")
    public EnvReport getReportById(@PathVariable Long id) {
        return reportService.getReportById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnvReport createReport(@RequestBody EnvReport report) {
        return reportService.createReport(report);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReport(@PathVariable Long id) {
        reportService.deleteReport(id);
    }
}
