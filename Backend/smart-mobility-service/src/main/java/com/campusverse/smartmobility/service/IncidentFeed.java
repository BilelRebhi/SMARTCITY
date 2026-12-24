package com.campusverse.smartmobility.service;

import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.*;

@Entity
class RoadIncident {
    @Id Long id;
    double latitude;
    double longitude;
}

interface IncidentStore extends JpaRepository<RoadIncident, Long> {}

@Component
@ConditionalOnProperty(name = "mobility.rabbit.enabled", havingValue = "true")
class IncidentFeed {
    private final IncidentStore store;
    IncidentFeed(IncidentStore store) { this.store = store; }

    @RabbitListener(queuesToDeclare = @Queue("mobility.incidents"))
    void receive(String event) {
        String[] data = event.split(",");
        if (data.length != 4) return;
        try {
            RoadIncident incident = new RoadIncident();
            incident.id = Long.valueOf(data[0]);
            if ("false".equals(data[1])) {
                store.deleteById(incident.id);
            } else if ("true".equals(data[1])) {
                incident.latitude = Double.parseDouble(data[2]);
                incident.longitude = Double.parseDouble(data[3]);
                if (Math.abs(incident.latitude) <= 90 && Math.abs(incident.longitude) <= 180)
                    store.save(incident);
            }
        } catch (NumberFormatException ignored) { /* Invalid event, do not requeue. */ }
    }
}
