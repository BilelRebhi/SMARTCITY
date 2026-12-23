package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.dto.EnvReportRequest;
import tn.esprit.ecocityservice.ecocity.dto.EnvReportResponse;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;

import java.time.LocalDate;
import java.util.List;

public interface EnvReportService {

    List<EnvReportResponse> findAll(Long zoneId, Indicator indicator, LocalDate from, LocalDate to);

    EnvReportResponse findById(Long id);

    EnvReportResponse create(EnvReportRequest request);

    EnvReportResponse update(Long id, EnvReportRequest request);

    void delete(Long id);
}
