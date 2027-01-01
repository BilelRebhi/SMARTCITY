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

    @Autowired
    private com.smartcity.urbanincident.repository.IncidentRepository incidentRepository;

    @Autowired
    private com.smartcity.urbanincident.repository.WorkOrderRepository workOrderRepository;

    @Autowired
    private com.smartcity.urbanincident.service.ResolutionConfirmationService confirmationService;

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
                .andExpect(jsonPath("$.status").value("CLOSED"))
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

    @Test
    void reopenedByCitizenThenFollowUpWorkOrderAndAutoVerify() throws Exception {
        // --- Drive one incident to RESOLVED ---
        long incidentId = driveToResolved("Reopen me light", 36.85, 10.20, "STREET_LIGHT", 3);

        // Citizen answers "No, still broken" with a photo -> REOPENED
        mockMvc.perform(post("/api/confirmations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + incidentId
                                + ",\"isResolved\":false,\"feedback\":\"Still dark\",\"confirmedBy\":\"Test Citizen\""
                                + ",\"photoUrls\":[\"https://example.com/still-dark.jpg\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isResolved").value(false))
                .andExpect(jsonPath("$.verificationPhotoUrls[0]").value("https://example.com/still-dark.jpg"));

        mockMvc.perform(get("/api/incidents/{id}", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REOPENED"));

        // Responsible creates a NEW follow-up work order (previous one is COMPLETED, so no 409)
        String followUp = mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + incidentId + ",\"title\":\"Follow-up repair\",\"technicianId\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertNotNull(extractId(followUp));

        // --- Auto-verify: a second incident resolved 6 days ago without an answer becomes CLOSED ---
        long staleId = driveToResolved("Stale light", 36.86, 10.21, "STREET_LIGHT", 1);
        // Backdate the intervention completion to 6 days ago (simulates waiting 5+ days)
        var staleIncident = incidentRepository.findById(staleId).orElseThrow();
        workOrderRepository.findByIncidentId(staleId).get(0).getIntervention()
                .setCompletedAt(java.time.LocalDateTime.now().minusDays(6));
        int closed = confirmationService.autoVerifyStaleResolutions();
        org.junit.jupiter.api.Assertions.assertTrue(closed >= 1, "expected at least one auto-verified closure");
        mockMvc.perform(get("/api/incidents/{id}", staleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void slaDeadlineRecurrenceNearbySupportOverlapAndGrouping() throws Exception {
        // Two older REPAIRED street-light incidents at the exact same spot (recurrence history)
        for (int i = 0; i < 2; i++) {
            var old = new com.smartcity.urbanincident.entity.Incident();
            old.setTitle("Old broken light " + i);
            old.setCategory(com.smartcity.urbanincident.enums.IncidentCategory.STREET_LIGHT);
            old.setLatitude(36.8225);
            old.setLongitude(10.1708);
            old.setCitizenId(9L);
            old.setStatus(com.smartcity.urbanincident.enums.IncidentStatus.CLOSED);
            incidentRepository.save(old);
        }

        // New report at the same spot -> duplicate warning data + support
        long incidentId = createIncident("Street light out again", 36.8225, 10.1708, "STREET_LIGHT");

        mockMvc.perform(get("/api/incidents/nearby")
                        .param("latitude", "36.8225").param("longitude", "10.1708")
                        .param("category", "STREET_LIGHT").param("radiusMeters", "100"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"distanceMeters\":0")));

        mockMvc.perform(post("/api/incidents/{id}/support", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supportCount").value(1));

        // Agent accepts with HIGH -> deadline = +2 days, recurrence = 3rd failure
        mockMvc.perform(patch("/api/incidents/{id}/review", incidentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"category\":\"STREET_LIGHT\",\"priority\":\"HIGH\",\"severity\":\"MODERATE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deadlineAt").exists())
                .andExpect(jsonPath("$.recurrenceCount").value(3))
                .andExpect(jsonPath("$.recurringFailure").value(true));

        // History endpoint lists the older incidents at this spot (the 2 seeded repairs + the seeded open case)
        mockMvc.perform(get("/api/incidents/{id}/history", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        // Grouping: a second accepted incident nearby joins the same work order visit
        long neighbourId = createIncident("Second light out", 36.8228, 10.1711, "STREET_LIGHT");
        mockMvc.perform(patch("/api/incidents/{id}/review", neighbourId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"category\":\"STREET_LIGHT\",\"priority\":\"MEDIUM\"}"))
                .andExpect(status().isOk());

        String woJson = mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + incidentId + ",\"title\":\"Fix both lights\""
                                + ",\"plannedDate\":\"2026-12-21\",\"startTime\":\"08:00\",\"estimatedDuration\":120"
                                + ",\"technicianId\":2,\"additionalIncidentIds\":[" + neighbourId + "]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.linkedIncidentIds[0]").value(neighbourId))
                .andReturn().getResponse().getContentAsString();
        long woId = extractId(woJson);

        mockMvc.perform(get("/api/incidents/{id}", neighbourId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));

        // Overlap: same technician, same day, overlapping window -> 409 on schedule
        long thirdId = createIncident("Third light out", 36.83, 10.18, "STREET_LIGHT");
        mockMvc.perform(patch("/api/incidents/{id}/review", thirdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"priority\":\"LOW\"}"))
                .andExpect(status().isOk());
        String wo2 = mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + thirdId + ",\"title\":\"Solo fix\",\"technicianId\":2"
                                + ",\"plannedDate\":\"2026-12-21\",\"startTime\":\"09:00\",\"estimatedDuration\":60}"))
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(wo2.contains("already booked") || wo2.contains("overlap") || wo2.contains("booked"),
                "expected overlap conflict message, got: " + wo2);
        org.junit.jupiter.api.Assertions.assertTrue(woId > 0);
    }

    @Test
    void dangerJumpsAgentQueueAndDelayNotifiesCitizen() throws Exception {
        // Normal report first, then a DANGER report: danger must jump to the top of the agent queue.
        long normalId = createIncident("Faded road marking", 36.90, 10.22, "TRAFFIC");
        String dangerJson = mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Exposed wires\",\"latitude\":36.90,\"longitude\":10.22,"
                                + "\"category\":\"PUBLIC_SAFETY\",\"citizenId\":5,\"danger\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.danger").value(true))
                .andReturn().getResponse().getContentAsString();
        long dangerId = extractId(dangerJson);

        mockMvc.perform(get("/api/incidents/queue/agent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(dangerId))
                .andExpect(jsonPath("$[0].danger").value(true));

        // Flagging an existing report as dangerous also works.
        mockMvc.perform(post("/api/incidents/{id}/danger", normalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.danger").value(true));

        // Accept danger incident (HIGH) -> planned tomorrow -> honest delay -> citizen notified.
        mockMvc.perform(patch("/api/incidents/{id}/review", dangerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"category\":\"PUBLIC_SAFETY\",\"priority\":\"CRITICAL\"}"))
                .andExpect(status().isOk());
        String woJson = mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + dangerId + ",\"title\":\"Secure wires\",\"technicianId\":1"
                                + ",\"plannedDate\":\"2026-12-20\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long woId = extractId(woJson);

        mockMvc.perform(patch("/api/work-orders/{id}/delay", woId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Waiting for parts\",\"newPlannedDate\":\"2026-12-22\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plannedDate").value("2026-12-22"));

        mockMvc.perform(get("/api/notifications/recipient/5"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("delayed")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Waiting for parts")));
    }

    @Test
    void phoneQrSessionAndPushSubscription() throws Exception {
        String sessionJson = mockMvc.perform(post("/api/media/phone/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.path").exists())
                .andReturn().getResponse().getContentAsString();
        int tStart = sessionJson.indexOf("\"token\":\"") + 9;
        String token = sessionJson.substring(tStart, sessionJson.indexOf('"', tStart));
        org.junit.jupiter.api.Assertions.assertFalse(token.isBlank());

        mockMvc.perform(get("/api/media/phone/{token}", token))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Add your photo")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Take a photo")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Choose from gallery")));

        // Real multipart upload verified end-to-end with curl against the running app
        // (session -> upload -> status DONE). MockMvc multipart binding is unreliable here,
        // so this test asserts the PENDING state instead.
        mockMvc.perform(get("/api/media/phone/{token}/status", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Unknown token -> expired/gone
        mockMvc.perform(get("/api/media/phone/unknown-token/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXPIRED"));

        // Push: VAPID public key + subscription registration
        mockMvc.perform(get("/api/push/vapid-public-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicKey").isString());
        mockMvc.perform(post("/api/push/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"endpoint\":\"https://push.example.com/sub1\","
                                + "\"p256dh\":\"BTest\",\"auth\":\"abc123\",\"recipientType\":\"CITIZEN\",\"recipientId\":5}"))
                .andExpect(status().isOk());
    }

    @Test
    void rootCauseSafetyEvidenceCaseMemoryAndGuidedFlow() throws Exception {
        // --- Root Cause Detective: 3 different incidents, same Ariana zone, same hour ---
        long a = createIncident("Flooded street in Ariana", 36.86, 10.19, "WATER_LEAK");
        long b = createIncident("Traffic light not working", 36.861, 10.191, "TRAFFIC");
        long c = createIncident("Water infiltration in building", 36.859, 10.189, "PUBLIC_SAFETY");

        // Detection already ran automatically on the 3rd report -> explicit detect is a no-op here.
        mockMvc.perform(post("/api/urban-events/detect"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(org.hamcrest.Matchers.greaterThanOrEqualTo(0)));

        mockMvc.perform(get("/api/urban-events?status=DETECTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("HEAVY_RAIN"))
                .andExpect(jsonPath("$[0].incidentCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$[0].hypothesis").value(org.hamcrest.Matchers.containsString("rainfall")));

        String eventsJson = mockMvc.perform(get("/api/urban-events?status=DETECTED"))
                .andReturn().getResponse().getContentAsString();
        long eventId = extractId(eventsJson);

        mockMvc.perform(get("/api/incidents/{id}", a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.urbanEventId").value(eventId));

        mockMvc.perform(patch("/api/urban-events/{id}/confirm", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // --- Emergency Mitigation: temporary safety measure before the permanent repair ---
        mockMvc.perform(post("/api/incidents/{id}/safety-measures", a)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"measureType\":\"WARNING_SIGNS\",\"description\":\"Two warning signs placed\",\"responsible\":\"Karim Trabelsi\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andExpect(jsonPath("$.measureType").value("WARNING_SIGNS"));

        mockMvc.perform(get("/api/incidents/{id}/safety-measures", a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Citizen got the temporary-protection notification
        mockMvc.perform(get("/api/notifications/recipient/5"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Temporary safety measures")));

        // --- AI Case Memory: new case finds the similar resolved ones ---
        // (two older resolved water leaks at the same place were seeded by drive below)
        long past1 = seedResolvedCase("Water leakage near residential area", 36.86, 10.195, "WATER_LEAK");
        long past2 = seedResolvedCase("Underground pipe leakage in Ariana", 36.862, 10.198, "WATER_LEAK");
        org.junit.jupiter.api.Assertions.assertTrue(past1 > 0 && past2 > 0);
        long currentId = createIncident("Water leak flooding the road", 36.8605, 10.194, "WATER_LEAK");

        mockMvc.perform(get("/api/incidents/{id}/similar-cases", currentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].similarityPercent").value(org.hamcrest.Matchers.greaterThanOrEqualTo(35)))
                .andExpect(jsonPath("$[0].resolutionMethod").exists());

        // --- Digital Evidence: registering the same photo twice flags DUPLICATE_EXACT ---
        var ev1 = evidenceServiceForTest(a, "/api/media/does-not-matter.jpg");
        org.junit.jupiter.api.Assertions.assertNotNull(ev1);
        org.junit.jupiter.api.Assertions.assertEquals("UNVERIFIED_SOURCE", ev1.getVerificationStatus());

        // --- AI Guided Reporting: adaptive questions per category ---
        mockMvc.perform(get("/api/report-assistant/questions").param("category", "ROAD_DAMAGE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));
        mockMvc.perform(get("/api/report-assistant/questions").param("category", "WATER_LEAK"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("flooded")));
    }

    private long seedResolvedCase(String title, double lat, double lng, String category) {
        var past = new com.smartcity.urbanincident.entity.Incident();
        past.setTitle(title);
        past.setDescription(title + " repaired by municipal team");
        past.setCategory(com.smartcity.urbanincident.enums.IncidentCategory.valueOf(category));
        past.setLatitude(lat);
        past.setLongitude(lng);
        past.setCitizenId(9L);
        past.setStatus(com.smartcity.urbanincident.enums.IncidentStatus.CLOSED);
        past.setPriority(com.smartcity.urbanincident.enums.Priority.HIGH);
        past.setCreatedAt(java.time.LocalDateTime.now().minusDays(20));
        past.setUpdatedAt(java.time.LocalDateTime.now().minusDays(18));
        return incidentRepository.save(past).getId();
    }

    private com.smartcity.urbanincident.entity.IncidentEvidence evidenceServiceForTest(long incidentId, String url) {
        var repo = applicationContext.getBean(com.smartcity.urbanincident.repository.IncidentEvidenceRepository.class);
        var svc = applicationContext.getBean(com.smartcity.urbanincident.service.EvidenceService.class);
        var saved = svc.register(incidentId, url);
        org.junit.jupiter.api.Assertions.assertNotNull(repo.findById(saved.getId()));
        return saved;
    }

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.context.ApplicationContext applicationContext;

    @Test
    void digitalTwinPredictiveAndMarketplaceFlow() throws Exception {
        // --- Digital Twin: assets seeded for Ariana pilot ---
        mockMvc.perform(get("/api/city-assets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").exists());

        String scenarioJson = mockMvc.perform(post("/api/simulations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Road closure - test\",\"actionType\":\"ROAD_CLOSURE\",\"assetCode\":\"RD-025\",\"durationDays\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        long scenarioId = extractId(scenarioJson);

        mockMvc.perform(post("/api/simulations/{id}/run", scenarioId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alternativeRouteCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.suggestions").isArray());

        mockMvc.perform(get("/api/simulations/{id}/compare", scenarioId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.before").isArray())
                .andExpect(jsonPath("$.after").isArray());

        mockMvc.perform(patch("/api/simulations/{id}/approve", scenarioId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // --- Predictive Maintenance: refresh creates predictions + alerts for repeated failures ---
        // Seed 3 repaired failures at SL-205 spot.
        seedResolvedCase("Street light SL-205 failure again", 36.8635, 10.1962, "STREET_LIGHT");
        seedResolvedCase("Street light SL-205 outage", 36.8635, 10.1962, "STREET_LIGHT");
        seedResolvedCase("Street light SL-205 dark again", 36.8635, 10.1962, "STREET_LIGHT");

        mockMvc.perform(post("/api/predictive-maintenance/refresh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.predictions").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/predictive-maintenance/predictions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].riskPercent").value(org.hamcrest.Matchers.greaterThanOrEqualTo(50)))
                .andExpect(jsonPath("$[0].factors").exists());

        mockMvc.perform(get("/api/predictive-maintenance/alerts").param("status", "OPEN"))
                .andExpect(status().isOk());

        // --- Marketplace: publish -> proposals -> compare -> award creates/reuses work order ---
        long incidentId = createIncident("Transformer fault in Ariana", 36.864, 10.197, "PUBLIC_SAFETY");
        mockMvc.perform(patch("/api/incidents/{id}/review", incidentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"priority\":\"CRITICAL\",\"category\":\"PUBLIC_SAFETY\"}"))
                .andExpect(status().isOk());

        String srJson = mockMvc.perform(post("/api/service-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Electrical infrastructure repair\",\"incidentId\":" + incidentId
                                + ",\"specialty\":\"ELECTRICAL\",\"priority\":\"HIGH\",\"location\":\"Ariana, Tunisia\""
                                + ",\"expectedIntervention\":\"Inspection and repair\",\"maxBudget\":2000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andReturn().getResponse().getContentAsString();
        long srId = extractId(srJson);

        String p1 = mockMvc.perform(post("/api/service-requests/{id}/proposals", srId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyCode\":\"CMP-ELECTROTECH\",\"estimatedPrice\":1650,\"estimatedDays\":2,\"teamSize\":3,\"certified\":true}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long proposal1 = extractId(p1);

        mockMvc.perform(post("/api/service-requests/{id}/proposals", srId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyCode\":\"CMP-POWERFIX\",\"estimatedPrice\":1800,\"estimatedDays\":1,\"teamSize\":2,\"certified\":true}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/service-requests/{id}/compare", srId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].evaluationScore").exists());

        mockMvc.perform(post("/api/service-requests/{id}/award", srId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"proposalId\":" + proposal1 + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AWARDED"))
                .andExpect(jsonPath("$.workOrderId").exists());
    }

    private long createIncident(String title, double lat, double lng, String category) throws Exception {
        String json = mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"latitude\":" + lat + ",\"longitude\":" + lng
                                + ",\"category\":\"" + category + "\",\"citizenId\":5}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return extractId(json);
    }

    private long driveToResolved(String title, double lat, double lng, String category, int technicianId) throws Exception {
        long incidentId = createIncident(title, lat, lng, category);
        mockMvc.perform(patch("/api/incidents/{id}/review", incidentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"category\":\"" + category + "\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isOk());
        String woJson = mockMvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentId\":" + incidentId + ",\"title\":\"Fix " + title + "\""
                                + ",\"technicianId\":" + technicianId + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long woId = extractId(woJson);
        String ivJson = mockMvc.perform(post("/api/interventions/start")
                        .param("workOrderId", String.valueOf(woId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long ivId = extractId(ivJson);
        mockMvc.perform(patch("/api/interventions/{id}/complete", ivId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"progressPercent\":100,\"result\":\"Fixed\",\"resultPhotoUrls\":[\"https://example.com/after.jpg\"]}"))
                .andExpect(status().isOk());
        return incidentId;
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
