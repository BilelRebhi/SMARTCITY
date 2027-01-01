package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.dto.AlertRequest;
import tn.esprit.ecocityservice.ecocity.dto.ReadingRequest;
import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.enums.AlertSeverity;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.ThresholdDirection;
import tn.esprit.ecocityservice.ecocity.mapper.ReadingMapper;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import tn.esprit.ecocityservice.ecocity.repository.MonitoringStationRepository;
import tn.esprit.ecocityservice.ecocity.repository.PollutionAlertRepository;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadingServiceImplTest {

    @Mock
    private MeasurementRepository measurementRepository;

    @Mock
    private MonitoringStationRepository stationRepository;

    @Mock
    private PollutionAlertRepository alertRepository;

    @Mock
    private ThresholdRepository thresholdRepository;

    @Mock
    private PollutionAlertService alertService;

    @Mock
    private ReadingMapper readingMapper;

    @InjectMocks
    private ReadingServiceImpl readingService;

    private MonitoringStation station;
    private Threshold threshold;

    @BeforeEach
    void setUp() {
        station = new MonitoringStation();
        station.setId(4L);
        when(stationRepository.findById(4L)).thenReturn(Optional.of(station));

        threshold = new Threshold();
        threshold.setId(8L);
        threshold.setIndicator(Indicator.PM10);
        threshold.setMaxValue(50.0);
        threshold.setUnit(Indicator.PM10.getUnit());
        threshold.setSeverity(AlertSeverity.HIGH);
        threshold.setActive(true);

        when(measurementRepository.save(any(Measurement.class))).thenAnswer(invocation -> {
            Measurement measurement = invocation.getArgument(0);
            measurement.setId(12L);
            return measurement;
        });
        when(readingMapper.toResponse(any(Measurement.class))).thenReturn(null);
    }

    @Test
    void createRaisesAlertWhenValidReadingExceedsActiveThreshold() {
        when(thresholdRepository.findByIndicatorAndActiveTrue(Indicator.PM10))
                .thenReturn(Optional.of(threshold));
        when(alertRepository.existsByMeasurementStationIdAndIndicatorAndStatus(
                4L, Indicator.PM10, AlertStatus.OPEN)).thenReturn(false);

        readingService.create(new ReadingRequest(4L, Indicator.PM10, 72.5, null, null, null));

        verify(alertService).create(new AlertRequest(12L, 8L));
    }

    @Test
    void createDoesNotRaiseAlertWhenReadingIsBelowThreshold() {
        when(thresholdRepository.findByIndicatorAndActiveTrue(Indicator.PM10))
                .thenReturn(Optional.of(threshold));

        readingService.create(new ReadingRequest(4L, Indicator.PM10, 42.0, null, null, null));

        verify(alertService, never()).create(any(AlertRequest.class));
    }

    @Test
    void createRaisesAlertWhenReadingFallsBelowLowerBoundThreshold() {
        threshold.setDirection(ThresholdDirection.BELOW);
        when(thresholdRepository.findByIndicatorAndActiveTrue(Indicator.PM10))
                .thenReturn(Optional.of(threshold));
        when(alertRepository.existsByMeasurementStationIdAndIndicatorAndStatus(
                4L, Indicator.PM10, AlertStatus.OPEN)).thenReturn(false);

        readingService.create(new ReadingRequest(4L, Indicator.PM10, 42.0, null, null, null));

        verify(alertService).create(new AlertRequest(12L, 8L));
    }

    @Test
    void createDoesNotRaiseAlertWhenReadingIsAboveLowerBoundThreshold() {
        threshold.setDirection(ThresholdDirection.BELOW);
        when(thresholdRepository.findByIndicatorAndActiveTrue(Indicator.PM10))
                .thenReturn(Optional.of(threshold));

        readingService.create(new ReadingRequest(4L, Indicator.PM10, 72.5, null, null, null));

        verify(alertService, never()).create(any(AlertRequest.class));
    }
}
