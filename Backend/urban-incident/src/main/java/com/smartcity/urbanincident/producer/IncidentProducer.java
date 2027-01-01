package com.smartcity.urbanincident.producer;

import com.smartcity.urbanincident.config.RabbitMQConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class IncidentProducer {

    private final RabbitTemplate rabbitTemplate;

    public IncidentProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendIncidentNotification(String message) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.INCIDENT_QUEUE, message);
            log.info("Notification sent to RabbitMQ: {}", message);
        } catch (Exception ex) {
            log.warn("RabbitMQ unavailable, notification skipped: {}", ex.getMessage());
        }
    }
}
