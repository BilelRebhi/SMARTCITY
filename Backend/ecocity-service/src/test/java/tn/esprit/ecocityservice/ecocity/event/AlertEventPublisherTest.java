package tn.esprit.ecocityservice.ecocity.event;

import tn.esprit.ecocityservice.ecocity.config.RabbitConfig;
import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.entity.PollutionAlert;
import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.entity.Zone;
import tn.esprit.ecocityservice.ecocity.enums.AlertSeverity;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AlertEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private AlertEventPublisher publisher;

    @Test
    void alertRaisedPublishesPayloadWithRaisedRoutingKey() {
        PollutionAlert alert = alert();
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);

        publisher.alertRaised(alert);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitConfig.EXCHANGE), eq(RabbitConfig.ALERT_RAISED_KEY), payload.capture());
        PollutionAlertRaised event = assertInstanceOf(PollutionAlertRaised.class, payload.getValue());
        assertEquals(6L, event.alertId());
        assertEquals(3L, event.stationId());
        assertEquals(2L, event.zoneId());
        assertEquals(Indicator.PM10, event.indicator());
        assertEquals(72.5, event.value());
        assertEquals(50.0, event.thresholdValue());
    }

    @Test
    void alertResolvedPublishesPayloadWithResolvedRoutingKey() {
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);

        publisher.alertResolved(alert());

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitConfig.EXCHANGE), eq(RabbitConfig.ALERT_RESOLVED_KEY), payload.capture());
        PollutionAlertResolved event = assertInstanceOf(PollutionAlertResolved.class, payload.getValue());
        assertEquals(6L, event.alertId());
        assertEquals(2L, event.zoneId());
    }

    @Test
    void rabbitFailureDoesNotFailAlertOperation() {
        doThrow(new AmqpException("RabbitMQ unavailable"))
                .when(rabbitTemplate)
                .convertAndSend(eq(RabbitConfig.EXCHANGE), eq(RabbitConfig.ALERT_RAISED_KEY),
                        org.mockito.ArgumentMatchers.any(Object.class));

        assertDoesNotThrow(() -> publisher.alertRaised(alert()));
    }

    private PollutionAlert alert() {
        Zone zone = new Zone();
        zone.setId(2L);

        MonitoringStation station = new MonitoringStation();
        station.setId(3L);
        station.setZone(zone);

        Measurement measurement = new Measurement();
        measurement.setStation(station);

        Threshold threshold = new Threshold();
        threshold.setMaxValue(50.0);
        threshold.setUnit(Indicator.PM10.getUnit());

        PollutionAlert alert = new PollutionAlert();
        alert.setId(6L);
        alert.setIndicator(Indicator.PM10);
        alert.setValue(72.5);
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setTriggeredAt(LocalDateTime.of(2026, 12, 23, 12, 0));
        alert.setMeasurement(measurement);
        alert.setThreshold(threshold);
        return alert;
    }
}
