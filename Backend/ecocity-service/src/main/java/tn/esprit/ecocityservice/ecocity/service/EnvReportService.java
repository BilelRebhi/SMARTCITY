package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.EnvReport;

import java.util.List;

public interface EnvReportService {
    List<EnvReport> getAllReports();
    EnvReport getReportById(Long id);
    EnvReport createReport(EnvReport report);
    void deleteReport(Long id);
}
