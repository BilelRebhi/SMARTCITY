package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.dto.EnvReportRequest;
import tn.esprit.ecocityservice.ecocity.dto.EnvReportResponse;
import tn.esprit.ecocityservice.ecocity.entity.EnvReport;
import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.Zone;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import tn.esprit.ecocityservice.ecocity.exception.InvalidRequestException;
import tn.esprit.ecocityservice.ecocity.mapper.EnvReportMapper;
import tn.esprit.ecocityservice.ecocity.repository.EnvReportRepository;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import tn.esprit.ecocityservice.ecocity.repository.ZoneRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnvReportServiceImplTest {

    @Mock
    private EnvReportRepository reportRepository;

    @Mock
    private ZoneRepository zoneRepository;

    @Mock
    private MeasurementRepository measurementRepository;

    @Mock
    private EnvReportMapper reportMapper;

    @InjectMocks
    private EnvReportServiceImpl reportService;

    private Zone zone;

    @BeforeEach
    void setUp() {
        zone = new Zone();
        zone.setId(3L);
        zone.setName("North");
    }

    private void stubSuccessfulReportPersistence() {
        doAnswer(invocation -> {
            EnvReportRequest request = invocation.getArgument(0);
            Zone requestZone = invocation.getArgument(1);
            EnvReport report = invocation.getArgument(2);
            report.setZone(requestZone);
            report.setIndicator(request.indicator());
            report.setPeriodStart(request.periodStart());
            report.setPeriodEnd(request.periodEnd());
            return null;
        }).when(reportMapper).updateEntity(any(), any(), any());
        when(reportMapper.toResponse(any(EnvReport.class))).thenAnswer(invocation -> {
            EnvReport report = invocation.getArgument(0);
            return new EnvReportResponse(
                    report.getId(),
                    report.getZone().getId(),
                    report.getZone().getName(),
                    report.getIndicator(),
                    report.getPeriodStart(),
                    report.getPeriodEnd(),
                    report.getAvgValue(),
                    report.getMaxValue());
        });
        when(reportRepository.save(any(EnvReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createCalculatesAverageAndMaximumForZoneIndicatorAndInclusivePeriod() {
        when(zoneRepository.findById(3L)).thenReturn(Optional.of(zone));
        stubSuccessfulReportPersistence();

        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 2);
        when(measurementRepository.findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
                3L, Indicator.PM10, MeasurementQuality.VALID,
                start.atStartOfDay(), end.atTime(LocalTime.MAX)))
                .thenReturn(List.of(
                        measurement(10.0, start.atTime(8, 0)),
                        measurement(30.0, end.atTime(20, 0))));

        EnvReportResponse response = reportService.create(
                new EnvReportRequest(3L, Indicator.PM10, start, end));

        assertEquals(Indicator.PM10, response.indicator());
        assertEquals(20.0, response.avgValue());
        assertEquals(30.0, response.maxValue());
        verify(measurementRepository).findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
                3L, Indicator.PM10, MeasurementQuality.VALID,
                start.atStartOfDay(), end.atTime(LocalTime.MAX));
    }

    @Test
    void createRejectsPeriodWithNoValidReadings() {
        when(zoneRepository.findById(3L)).thenReturn(Optional.of(zone));

        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 2);
        when(measurementRepository.findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
                3L, Indicator.PM10, MeasurementQuality.VALID,
                start.atStartOfDay(), end.atTime(LocalTime.MAX)))
                .thenReturn(List.of());

        assertThrows(InvalidRequestException.class, () -> reportService.create(
                new EnvReportRequest(3L, Indicator.PM10, start, end)));

        verify(reportRepository, never()).save(any(EnvReport.class));
    }

    @Test
    void createRejectsReversedPeriod() {
        LocalDate start = LocalDate.of(2026, 12, 2);
        LocalDate end = LocalDate.of(2026, 12, 1);

        assertThrows(InvalidRequestException.class, () -> reportService.create(
                new EnvReportRequest(3L, Indicator.PM10, start, end)));

        verify(measurementRepository, never())
                .findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
                        any(), any(), any(), any(), any());
    }

    private Measurement measurement(double value, LocalDateTime recordedAt) {
        Measurement measurement = new Measurement();
        measurement.setValue(value);
        measurement.setRecordedAt(recordedAt);
        measurement.setQuality(MeasurementQuality.VALID);
        return measurement;
    }
}
