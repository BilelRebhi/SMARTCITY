package com.smartcity.urbanincident.producer;

import com.smartcity.urbanincident.entity.Incident;
import jakarta.persistence.*;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class MobilityEvents {
    private static final String CHANNEL = "mobility.incidents";
    private final RabbitTemplate rabbit;

    public MobilityEvents(RabbitTemplate rabbit) { this.rabbit = rabbit; }

    @Bean
    public Queue mobilityQueue() { return new Queue(CHANNEL, true); }

    @PostPersist @PostUpdate
    public void changed(Incident incident) {
        boolean traffic = switch (incident.getCategory()) {
            case TRAFFIC, ROAD_DAMAGE -> true;
            default -> false;
        };
        boolean active = switch (incident.getStatus()) {
            case REJECTED, RESOLVED, VERIFIED, CLOSED, CANCELLED -> false;
            default -> true;
        };
        publish(incident, traffic && active && incident.getLatitude() != null && incident.getLongitude() != null);
    }

    @PostRemove
    public void removed(Incident incident) { publish(incident, false); }

    private void publish(Incident i, boolean active) {
        String event = i.getId() + "," + active + "," + i.getLatitude() + "," + i.getLongitude();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() {
                try { rabbit.convertAndSend(CHANNEL, event); }
                catch (RuntimeException e) { log.warn("Mobility event delivery failed for {}", i.getId(), e); }
            }
        });
    }
}
