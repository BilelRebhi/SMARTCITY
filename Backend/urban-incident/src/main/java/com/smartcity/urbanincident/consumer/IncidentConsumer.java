package com.smartcity.urbanincident.consumer;

import com.smartcity.urbanincident.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class IncidentConsumer {

    @RabbitListener(queues = RabbitMQConfig.INCIDENT_QUEUE)
    public void receiveIncidentNotification(String message) {
        System.out.println("===========================");
        System.out.println("    NOUVELLE NOTIFICATION   ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }
}
