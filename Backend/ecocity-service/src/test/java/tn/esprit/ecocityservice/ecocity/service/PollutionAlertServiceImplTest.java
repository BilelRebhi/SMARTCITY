package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.dto.AlertResponse;
import tn.esprit.ecocityservice.ecocity.entity.PollutionAlert;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.event.AlertEventPublisher;
import tn.esprit.ecocityservice.ecocity.exception.BusinessRuleException;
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
                    current.getId(), current.getIndicator(), current.getValue(), null,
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
}
