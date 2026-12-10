package com.smartcity.urbanincident.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String INCIDENT_QUEUE = "incidentQueue";
    public static final String NOTIFICATION_QUEUE = "notificationQueue";

    @Bean
    public Queue incidentQueue() {
        return new Queue(INCIDENT_QUEUE, true);
    }

    @Bean
    public Queue notificationQueue() {
        return new Queue(NOTIFICATION_QUEUE, true);
    }
}
