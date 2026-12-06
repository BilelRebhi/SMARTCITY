package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.EnvReport;
import tn.esprit.ecocityservice.ecocity.repository.EnvReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EnvReportServiceImpl implements EnvReportService {

    private final EnvReportRepository reportRepository;
    private final ZoneService zoneService;

    @Override
    public List<EnvReport> getAllReports() {
        return reportRepository.findAll();
    }

    @Override
    public EnvReport getReportById(Long id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found: " + id));
    }

    @Override
    public EnvReport createReport(EnvReport report) {
        if (report.getZone() == null || report.getZone().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "zone.id is required");
        }
        if (report.getPeriodStart() == null || report.getPeriodEnd() == null
                || report.getPeriodEnd().isBefore(report.getPeriodStart())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid period");
        }
        report.setId(null);
        report.setZone(zoneService.getZoneById(report.getZone().getId()));
        return reportRepository.save(report);
    }

    @Override
    public void deleteReport(Long id) {
        reportRepository.delete(getReportById(id));
    }
}
