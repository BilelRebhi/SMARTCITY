package com.smartcity.urbanincident;

import com.smartcity.urbanincident.client.MobilityClient;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end workflow from the presentation ("How the workflow moves"):
 * CITIZEN reports -> MUNICIPALITY AGENT reviews -> RESPONSIBLE (admin) organizes
 * -> TECHNICIAN executes -> citizen verifies the resolution.
 * Runs against in-memory H2, with security disabled (dev/Swagger mode).
 */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "app.security.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class UrbanIncidentApplicationTests {

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @MockBean
    private MobilityClient mobilityClient;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void fullFourActorWorkflowWithBusinessRules() throws Exception {
        // ---------- 1. CITIZEN reports an incident (description, photo URL, pinned location) ----------
        String incidentJson = mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Broken street light",
                                  "description": "Lamp out for two weeks, street is dark.",
                                  "category": "STREET_LIGHT",
                                  "latitude": 36.82,
                                  "longitude": 10.17,
                                  "address": "Belvedere Park, Tunis",
                                  "citizenId": 42,
                                  "citizenName": "Test Citizen",
                                  "photoUrls": ["https://example.com/light.jpg"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REPORTED"))
                .andExpect(jsonPath("$.title").value("Broken street light"))
                .andReturn().getResponse().getContentAsString();

        long incidentId = extractId(incidentJson);

        // Citizen appears in the agent queue
        mockMvc.perform(get("/api/incidents/queue/agent"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"id\":" + incidentId)));

        // ---------- 2. MUNICIPALITY AGENT reviews: accept + category + priority ----------
        mockMvc.perform(patch("/api/incidents/{id}/review", incidentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "decision": "ACCEPT",
                                  "category": "STREET_LIGHT",
                                  "priority": "HIGH",
                                  "severity": "MODERATE",
                                  "reviewedBy": "Nadia Agent"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.category").value("STREET_LIGHT"));

        // Reviewing twice is forbidden
        mockMvc.perform(patch("/api/incidents/{id}/review", incidentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\"}"))
                .andExpect(status().isBadRequest());

        // ---------- 3. MUNICIPALITY RESPONSIBLE (admin) organizes: work order + technician + schedule ----------
        String workOrderJson = mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "incidentId": %d,
                                  "title": "Replace street lamp",
                                  "description": "Replace bulb and check wiring",
                                  "priority": "HIGH",
                                  "plannedDate": "2026-12-20",
                                  "startTime": "08:00",
                                  "estimatedDuration": 120,
                                  "technicianId": 1
                                }
                                """.formatted(incidentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.technicianId").value(1))
                .andReturn().getResponse().getContentAsString();
        long workOrderId = extractId(workOrderJson);

        // Business rule: one work order per incident -> second creation is a conflict
        mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + incidentId + ",\"title\":\"Duplicate\"}"))
                .andExpect(status().isConflict());

        // Incident moved to ASSIGNED
        mockMvc.perform(get("/api/incidents/{id}", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.workOrderId").value(workOrderId));

        // ---------- 4. TECHNICIAN executes: start, progress, complete with result ----------
        String interventionJson = mockMvc.perform(post("/api/interventions/start")
                        .param("workOrderId", String.valueOf(workOrderId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.progressPercent").value(0))
                .andExpect(jsonPath("$.technicianId").value(1))
                .andReturn().getResponse().getContentAsString();
        long interventionId = extractId(interventionJson);

        mockMvc.perform(patch("/api/interventions/{id}/progress", interventionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "progressPercent": 60,
                                  "workDescription": "Old bulb removed, new lamp fitted"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(60));

        // Resolution cannot be verified before the technician records a result
        mockMvc.perform(post("/api/confirmations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + incidentId + ",\"isResolved\":true}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/interventions/{id}/complete", interventionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "progressPercent": 100,
                                  "result": "Lamp replaced and tested: street is lit again",
                                  "resultPhotoUrls": ["https://example.com/after.jpg"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(100))
                .andExpect(jsonPath("$.completedAt").exists());

        mockMvc.perform(get("/api/incidents/{id}", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.workOrderProgress").value(100));

        // ---------- 5. CITIZEN verifies the resolution ----------
        mockMvc.perform(post("/api/confirmations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + incidentId
                                + ",\"isResolved\":true,\"feedback\":\"Perfect, thank you!\",\"confirmedBy\":\"Test Citizen\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isResolved").value(true));

        mockMvc.perform(get("/api/incidents/{id}", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"))
                .andExpect(jsonPath("$.resolutionVerified").value(true));

        // ---------- Status tracking: timeline shows every actor ----------
        mockMvc.perform(get("/api/incidents/{id}/timeline", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].actor").value("CITIZEN"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("MUNICIPALITY AGENT")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("MUNICIPALITY RESPONSIBLE")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("TECHNICIAN")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("RESOLUTION")));

        // Dashboard counters
        mockMvc.perform(get("/api/incidents/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncidents").exists())
                .andExpect(jsonPath("$.techniciansAvailable").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)));
    }

    @Test
    void rejectRequiresReason() throws Exception {
        String incidentJson = mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Noise at night","latitude":36.8,"longitude":10.18,"citizenId":7}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long incidentId = extractId(incidentJson);

        mockMvc.perform(patch("/api/incidents/{id}/review", incidentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECT\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/incidents/{id}/review", incidentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECT\",\"rejectionReason\":\"Duplicate report\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Duplicate report"));
    }

    private long extractId(String json) {
        // Minimal id extraction from our own API responses ({"id":123,...})
        int start = json.indexOf("\"id\":") + 5;
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        return Long.parseLong(json.substring(start, end).trim());
    }
}
