package com.campusverse.smartmobility.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"eureka.client.enabled=false", "mobility.rabbit.enabled=true"})
@ActiveProfiles("dev")
@EnabledIfSystemProperty(named = "mobility.smoke", matches = "true")
class IncidentRabbitTest {
    @Autowired IncidentStore store;
    private final HttpClient client = HttpClient.newHttpClient();

    // Requires a disposable Urban Incident instance and an isolated broker.
    private String send(String method, String path, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:18082/api/incidents" + path))
                .timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() / 100 == 2, method + " HTTP " + response.statusCode());
        return response.body();
    }

    @Test
    void roadIncidentArrivesThenDisappears() throws Exception {
        String json = send("POST", "", """
            {"title":"Mobility integration test","description":"Temporary road damage",
            "category":"ROAD_DAMAGE","latitude":36.81023,"longitude":10.17234,
            "citizenId":1,"citizenName":"Integration Test"}
            """);
        long id = new ObjectMapper().readTree(json).get("id").asLong();
        for (int n = 0; n < 100 && !store.existsById(id); n++) Thread.sleep(100);
        var incident = store.findById(id).orElseThrow();
        assertEquals(36.81023, incident.latitude, 0.000001);
        assertEquals(10.17234, incident.longitude, 0.000001);
        send("PATCH", "/" + id + "/status?status=RESOLVED", "");
        for (int n = 0; n < 100 && store.existsById(id); n++) Thread.sleep(100);
        assertFalse(store.existsById(id));
    }
}
