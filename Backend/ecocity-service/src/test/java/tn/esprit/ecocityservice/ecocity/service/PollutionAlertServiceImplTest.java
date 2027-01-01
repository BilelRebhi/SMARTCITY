package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.dto.AlertResponse;
import tn.esprit.ecocityservice.ecocity.dto.AlertRequest;
import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.entity.PollutionAlert;
import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.enums.AlertSeverity;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.ThresholdDirection;
import tn.esprit.ecocityservice.ecocity.event.AlertEventPublisher;
import tn.esprit.ecocityservice.ecocity.exception.BusinessRuleException;
import tn.esprit.ecocityservice.ecocity.exception.InvalidRequestException;
import tn.esprit.ecocityservice.ecocity.mapper.AlertMapper;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import tn.esprit.ecocityservice.ecocity.repository.PollutionAlertRepository;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PollutionAlertServiceImplTest {

    @Mock
    private PollutionAlertRepository alertRepository;

    @Mock
    private MeasurementRepository measurementRepository;

    @Mock
    private ThresholdRepository thresholdRepository;

    @Mock
    private AlertEventPublisher eventPublisher;

    @Mock
    private AlertMapper alertMapper;

    @InjectMocks
    private PollutionAlertServiceImpl alertService;

    @Test
    void alertCanBeAcknowledgedThenResolvedAndPublishesResolution() {
        PollutionAlert alert = new PollutionAlert();
        alert.setId(6L);
        when(alertRepository.findById(6L)).thenReturn(Optional.of(alert));
        when(alertMapper.toResponse(any(PollutionAlert.class))).thenAnswer(invocation -> {
            PollutionAlert current = invocation.getArgument(0);
            return new AlertResponse(
                    current.getId(), current.getIndicator(), current.getValue(), null, null,
                    current.getSeverity(), current.getStatus(), current.getTriggeredAt(),
                    null, null, null, null);
        });

        assertEquals(AlertStatus.ACKNOWLEDGED, alertService.updateStatus(6L, AlertStatus.ACKNOWLEDGED).status());
        assertEquals(AlertStatus.RESOLVED, alertService.updateStatus(6L, AlertStatus.RESOLVED).status());

        verify(eventPublisher).alertResolved(alert);
    }

    @Test
    void resolvedAlertCannotBeReopened() {
        PollutionAlert alert = new PollutionAlert();
        alert.setId(6L);
        alert.setStatus(AlertStatus.RESOLVED);
        when(alertRepository.findById(6L)).thenReturn(Optional.of(alert));

        assertThrows(BusinessRuleException.class,
                () -> alertService.updateStatus(6L, AlertStatus.OPEN));

        verify(eventPublisher, never()).alertResolved(any(PollutionAlert.class));
    }

    @Test
    void createsLowSeverityAlertWhenReadingFallsBelowThreshold() {
        Measurement measurement = measurement(42.0);
        Threshold threshold = threshold(ThresholdDirection.BELOW);
        when(measurementRepository.findById(12L)).thenReturn(Optional.of(measurement));
        when(thresholdRepository.findById(8L)).thenReturn(Optional.of(threshold));
        when(alertRepository.existsByMeasurementId(12L)).thenReturn(false);
        when(alertRepository.existsByMeasurementStationIdAndIndicatorAndStatus(
                4L, Indicator.CO2, AlertStatus.OPEN)).thenReturn(false);

        alertService.create(new AlertRequest(12L, 8L));

        org.mockito.ArgumentCaptor<PollutionAlert> captor =
                org.mockito.ArgumentCaptor.forClass(PollutionAlert.class);
        verify(alertRepository).save(captor.capture());
        assertEquals(AlertSeverity.LOW, captor.getValue().getSeverity());
        verify(eventPublisher).alertRaised(captor.getValue());

        // The alert keeps the limit it breached, even if the threshold is edited later.
        double limitWhenRaised = threshold.getMaxValue();
        threshold.setMaxValue(limitWhenRaised * 2);
        threshold.setDirection(ThresholdDirection.ABOVE);
        assertEquals(limitWhenRaised, captor.getValue().limitWhenRaised());
        assertEquals(ThresholdDirection.BELOW, captor.getValue().directionWhenRaised());
    }

    @Test
    void alertsRaisedBeforeTheSnapshotUseTheCurrentThreshold() {
        PollutionAlert oldAlert = new PollutionAlert();
        oldAlert.setThreshold(threshold(ThresholdDirection.BELOW));

        assertEquals(oldAlert.getThreshold().getMaxValue(), oldAlert.limitWhenRaised());
        assertEquals(ThresholdDirection.BELOW, oldAlert.directionWhenRaised());
    }

    @Test
    void rejectsReadingThatDoesNotBreachBelowThreshold() {
        Measurement measurement = measurement(1200.0);
        Threshold threshold = threshold(ThresholdDirection.BELOW);
        when(measurementRepository.findById(12L)).thenReturn(Optional.of(measurement));
        when(thresholdRepository.findById(8L)).thenReturn(Optional.of(threshold));

        assertThrows(InvalidRequestException.class,
                () -> alertService.create(new AlertRequest(12L, 8L)));

        verify(alertRepository, never()).save(any(PollutionAlert.class));
    }

    private Measurement measurement(double value) {
        MonitoringStation station = new MonitoringStation();
        station.setId(4L);
        Measurement measurement = new Measurement();
        measurement.setId(12L);
        measurement.setIndicator(Indicator.CO2);
        measurement.setValue(value);
        measurement.setStation(station);
        return measurement;
    }

    private Threshold threshold(ThresholdDirection direction) {
        Threshold threshold = new Threshold();
        threshold.setId(8L);
        threshold.setIndicator(Indicator.CO2);
        threshold.setMaxValue(1000.0);
        threshold.setSeverity(AlertSeverity.LOW);
        threshold.setDirection(direction);
        return threshold;
    }
}
