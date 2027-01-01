package com.campusverse.smartmobility.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"eureka.client.enabled=false", "mobility.rabbit.enabled=false", "management.health.rabbit.enabled=false"})
@ActiveProfiles("dev")
class NavigationContextTest {
    @Autowired IncidentStore store;
    @Test void eventLifecycle() {
        var feed = new IncidentFeed(store);
        feed.receive("51,true,36.8,10.1");
        assertTrue(store.existsById(51L));
        feed.receive("51,false,36.8,10.1");
        assertFalse(store.existsById(51L));
    }
}