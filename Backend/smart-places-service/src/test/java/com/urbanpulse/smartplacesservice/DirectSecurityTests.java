package com.urbanpulse.smartplacesservice;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import com.urbanpulse.smartplacesservice.entity.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.repository.*;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DirectSecurityTests {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static HttpServer keys;
    private static String issuer;
    private static RSAKey signingKey;

    @DynamicPropertySource
    static void configureIssuer(DynamicPropertyRegistry properties) throws Exception {
        signingKey = new RSAKeyGenerator(2048).keyID("test").generate();
        byte[] publicKeys = new JWKSet(signingKey.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        keys = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        keys.createContext("/realms/smart-city/protocol/openid-connect/certs", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, publicKeys.length);
                exchange.getResponseBody().write(publicKeys);
            }
        });
        keys.start();
        issuer = "http://127.0.0.1:" + keys.getAddress().getPort() + "/realms/smart-city";
        properties.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> issuer);
    }

    @AfterAll
    static void stopKeys() {
        if (keys != null) keys.stop(0);
    }

    @LocalServerPort int port;
    @Autowired PublicFacilityRepository facilities;
    @Autowired AvailabilitySlotRepository slots;
    @Autowired CommunityActivityRepository activities;
    private String alice;
    private String bob;
    private long facility;
    private long slot;
    private long activity;

    private JWTClaimsSet.Builder claims(String sub, String role) {
        return new JWTClaimsSet.Builder().issuer(issuer).subject(sub)
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .claim("typ", "Bearer").claim("azp", "smartcity-web")
                .claim("realm_access", Map.of("roles", List.of(role)))
                .claim("resource_access", Map.of("gateway", Map.of("roles", List.of("ADMIN"))));
    }

    private String sign(JWTClaimsSet.Builder claims, RSAKey key) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID("test").build(), claims.build());
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    @BeforeEach
    void prepare() throws Exception {
        alice = sign(claims("alice", "CITIZEN"), signingKey);
        bob = sign(claims("bob", "CITIZEN"), signingKey);
        var place = facilities.save(PublicFacility.builder().name("Library").address("Main")
                .status(FacilityStatus.ACTIVE).capacity(20).type(FacilityType.LIBRARY).build());
        facility = place.getId();
        LocalDateTime next = LocalDateTime.now().plusDays(2);
        slot = slots.save(AvailabilitySlot.builder().facility(place).startTime(next)
                .endTime(next.plusHours(1)).status(SlotStatus.AVAILABLE).maxReservations(5).build()).getId();
        activity = activities.save(CommunityActivity.builder().facility(place).title("Reading")
                .organizerId("staff").capacity(10).status(ActivityStatus.PUBLISHED)
                .startTime(next.plusHours(2)).endTime(next.plusHours(3)).build()).getId();
    }

    private JsonNode call(String token, String method, String path, String body, int status) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/smartPlaces/" + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        var response = CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), method + " " + path + " " + response.body());
        return response.body().isBlank() ? null : JSON.readTree(response.body());
    }

    private long create(String resource, String fields) throws Exception {
        var result = call(alice, "POST", resource, "{" + fields + "}", 201);
        assertEquals("alice", result.get("citizenId").asString());
        return result.get("id").asLong();
    }

    @Test
    void statisticsRequireStaffAndValidateFilters() throws Exception {
        String path = "statistics/overview";
        call(null, "GET", path, null, 401);
        call(alice, "GET", path, null, 403);
        String staff = sign(claims("staff", "MUNICIPAL_AGENT"), signingKey);
        var response = call(staff, "GET", path + "?facilityId=" + facility, null, 200);
        assertEquals(1L, response.get("totalFacilities").asLong());
        assertFalse(response.toString().contains("citizenId"));
        assertFalse(response.toString().contains("organizerId"));
        call(sign(claims("admin", "ADMIN"), signingKey), "GET", path, null, 200);
        call(staff, "GET", path + "?from=2027-02-02&to=2027-02-01", null, 400);
        call(staff, "GET", path + "?from=not-a-date", null, 400);
        call(staff, "GET", path + "?facilityId=0", null, 400);
        call(staff, "GET", path + "?facilityId=" + Long.MAX_VALUE, null, 404);
    }

    private String facilityBody(int capacity) {
        return """
                {"name":"Library","address":"Main","type":"LIBRARY","capacity":%d}
                """.formatted(capacity);
    }

    private void setActivityStatus(ActivityStatus status) {
        var event = activities.findById(activity).orElseThrow();
        if (status == ActivityStatus.ONGOING) {
            event.setStartTime(LocalDateTime.now().minusMinutes(15));
            event.setEndTime(LocalDateTime.now().plusMinutes(15));
        }
        event.setStatus(status);
        activities.save(event);
    }

    @Test
    void capacityTracksCombinedPendingAndApprovedParticipantsAndReopensSlots() throws Exception {
        String staff = sign(claims("staff", "ADMIN"), signingKey);
        String path = "facilities/" + facility;
        setActivityStatus(ActivityStatus.CANCELLED);
        long approved = create("reservations", reservationFields());
        call(staff, "PATCH", "reservations/" + approved + "/approve", null, 200);
        call(bob, "POST", "reservations",
                "{\"slotId\":" + slot + ",\"numberOfParticipants\":3}", 201);

        var error = call(staff, "PUT", path, facilityBody(3), 409);
        assertTrue(error.get("detail").asString().contains("4 participants"));
        assertEquals(20, facilities.findById(facility).orElseThrow().getCapacity().intValue());
        call(staff, "PUT", path, facilityBody(4), 200);
        assertEquals(SlotStatus.BOOKED, slots.findById(slot).orElseThrow().getStatus());
        call(staff, "PUT", path, facilityBody(25), 200);
        assertEquals(SlotStatus.AVAILABLE, slots.findById(slot).orElseThrow().getStatus());
    }

    @Test
    void reservationsInDifferentSlotsDoNotConsumeTheSameCapacity() throws Exception {
        String staff = sign(claims("staff", "ADMIN"), signingKey);
        setActivityStatus(ActivityStatus.CANCELLED);
        create("reservations", reservationFields());
        var next = LocalDateTime.now().plusDays(5);
        var second = slots.save(AvailabilitySlot.builder().facility(facilities.findById(facility).orElseThrow())
                .startTime(next).endTime(next.plusHours(1)).status(SlotStatus.AVAILABLE)
                .maxReservations(5).build());
        create("reservations", "\"slotId\":" + second.getId() + ",\"numberOfParticipants\":1");
        call(staff, "PUT", "facilities/" + facility, facilityBody(1), 200);
        assertEquals(SlotStatus.BOOKED, slots.findById(second.getId()).orElseThrow().getStatus());
    }

    @ParameterizedTest
    @ValueSource(strings = {"DRAFT", "PUBLISHED", "ONGOING"})
    void scheduledActivityProtectsCapacityAndPreventsClosure(String state) throws Exception {
        String staff = sign(claims("staff", "MUNICIPAL_AGENT"), signingKey);
        String path = "facilities/" + facility;
        setActivityStatus(ActivityStatus.valueOf(state));
        call(staff, "PUT", path, facilityBody(10), 200);
        var error = call(staff, "PUT", path, facilityBody(9), 409);
        assertTrue(error.get("detail").asString().contains("activity"));
        call(staff, "PATCH", path + "/status?status=INACTIVE", null, 409);
        call(staff, "DELETE", path, null, 409);
        var saved = facilities.findById(facility).orElseThrow();
        assertEquals(FacilityStatus.ACTIVE, saved.getStatus());
        assertEquals(10, saved.getCapacity().intValue());
        assertEquals(state, activities.findById(activity).orElseThrow().getStatus().name());
    }

    @Test
    void failedDeletionLeavesConfirmedRegistrationsAlone() throws Exception {
        String staff = sign(claims("staff", "ADMIN"), signingKey);
        long registration = create("registrations", registrationFields());
        call(staff, "DELETE", "facilities/" + facility, null, 409);
        var saved = call(alice, "GET", "registrations/" + registration, null, 200);
        assertEquals("CONFIRMED", saved.get("status").asString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"INACTIVE", "UNDER_MAINTENANCE", "CLOSED"})
    void closureProtectsBookingsUntilExplicitCancellationAndAllowsReactivation(String status) throws Exception {
        String staff = sign(claims("staff", "ADMIN"), signingKey);
        String path = "facilities/" + facility;
        setActivityStatus(ActivityStatus.CANCELLED);
        long id = create("reservations", reservationFields());
        String item = "reservations/" + id;
        var conflict = call(staff, "PATCH", path + "/status?status=" + status, null, 409);
        assertTrue(conflict.get("detail").asString().contains("reservations"));
        call(staff, "PATCH", item + "/approve", null, 200);
        call(staff, "DELETE", path, null, 409);
        assertEquals("APPROVED", call(alice, "GET", item, null, 200).get("status").asString());
        call(alice, "PATCH", item + "/cancel", "{\"reason\":\"Changed plans\"}", 200);
        call(staff, "PATCH", path + "/status?status=" + status, null, 200);
        call(staff, "PATCH", path + "/status?status=ACTIVE", null, 200);
        call(staff, "DELETE", path, null, 204);
        assertEquals(FacilityStatus.INACTIVE, facilities.findById(facility).orElseThrow().getStatus());
        call(staff, "PATCH", path + "/status?status=ACTIVE", null, 200);
        assertEquals("CANCELLED", call(alice, "GET", item, null, 200).get("status").asString());
    }

    @Test
    void elapsedSchedulesArePreservedAndDoNotPreventChanges() throws Exception {
        String staff = sign(claims("staff", "ADMIN"), signingKey);
        String path = "facilities/" + facility;
        long id = create("reservations", reservationFields());
        call(staff, "PATCH", "reservations/" + id + "/approve", null, 200);
        var past = LocalDateTime.now().minusDays(2);
        var booked = slots.findById(slot).orElseThrow();
        booked.setStartTime(past);
        booked.setEndTime(past.plusHours(1));
        slots.save(booked);
        var event = activities.findById(activity).orElseThrow();
        event.setStartTime(past.plusHours(2));
        event.setEndTime(past.plusHours(3));
        activities.save(event);

        call(staff, "PUT", path, facilityBody(1), 200);
        call(staff, "DELETE", path, null, 204);
        assertEquals(SlotStatus.AVAILABLE, slots.findById(slot).orElseThrow().getStatus());
        assertEquals(ActivityStatus.PUBLISHED, activities.findById(activity).orElseThrow().getStatus());
        assertEquals("APPROVED", call(alice, "GET", "reservations/" + id, null, 200)
                .get("status").asString());
    }

    private String activityBody(long host, LocalDateTime start, LocalDateTime end, int capacity) {
        return """
                {"facilityId":%d,"title":"Updated reading","description":"New description",
                 "organizerId":"organizer-2","startTime":"%s","endTime":"%s","capacity":%d,
                 "imageUrl":"https://example.org/reading.jpg"}
                """.formatted(host, start, end, capacity);
    }

    private PublicFacility secondHost() {
        return facilities.save(PublicFacility.builder().name("Second library").address("North")
                .status(FacilityStatus.ACTIVE).capacity(30).type(FacilityType.LIBRARY).build());
    }

    @Test
    void staffCanMoveDraftInBothDirectionsAndPreserveStatus() throws Exception {
        String agent = sign(claims("agent", "MUNICIPAL_AGENT"), signingKey);
        setActivityStatus(ActivityStatus.DRAFT);
        LocalDateTime start = LocalDateTime.now().plusDays(4).withNano(0);
        for (long host : List.of(secondHost().getId(), facility)) {
            var result = call(agent, "PUT", "activities/" + activity,
                    activityBody(host, start, start.plusHours(1), 12), 200);
            assertEquals(activity, result.get("id").asLong());
            assertEquals(host, result.get("facilityId").asLong());
            assertEquals("DRAFT", result.get("status").asString());
            var saved = activities.findById(activity).orElseThrow();
            assertEquals("Updated reading", saved.getTitle());
            assertEquals("New description", saved.getDescription());
            assertEquals("organizer-2", saved.getOrganizerId());
            assertEquals("https://example.org/reading.jpg", saved.getImageUrl());
            assertEquals(start, saved.getStartTime());
            assertEquals(start.plusHours(1), saved.getEndTime());
        }
    }

    @Test
    void publishedCorrectionsPreserveRegistrationsAndRecomputeRemainingPlaces() throws Exception {
        String admin = sign(claims("admin", "ADMIN"), signingKey);
        var event = activities.findById(activity).orElseThrow();
        long registration = create("registrations", registrationFields());
        var result = call(admin, "PUT", "activities/" + activity,
                activityBody(facility, event.getStartTime(), event.getEndTime(), 1), 200);
        assertEquals("PUBLISHED", result.get("status").asString());
        assertEquals(1L, result.get("registeredParticipants").asLong());
        assertEquals(0L, result.get("remainingPlaces").asLong());
        var row = call(alice, "GET", "registrations/" + registration, null, 200);
        assertEquals("CONFIRMED", row.get("status").asString());
        assertEquals("Updated reading", row.get("activityTitle").asString());
        assertEquals(activity, row.get("activityId").asLong());
        call(admin, "PUT", "activities/" + activity,
                activityBody(facility, event.getStartTime(), event.getEndTime(), 3), 200);
        assertEquals(2L, call(alice, "GET", "registrations/activity/" + activity + "/remaining",
                null, 200).asLong());
        call(alice, "PATCH", "registrations/" + registration + "/cancel", null, 200);
        var moved = call(admin, "PUT", "activities/" + activity,
                activityBody(secondHost().getId(), event.getStartTime(), event.getEndTime(), 3), 200);
        assertEquals("PUBLISHED", moved.get("status").asString());
        assertEquals("CANCELLED", call(alice, "GET", "registrations/" + registration, null, 200)
                .get("status").asString());
    }

    @Test
    void activeRegistrationsPreventMovesReschedulingAndExcessiveReductions() throws Exception {
        String admin = sign(claims("admin", "ADMIN"), signingKey);
        String path = "activities/" + activity;
        long first = create("registrations", registrationFields());
        call(bob, "POST", "registrations", "{" + registrationFields() + "}", 201);
        var event = activities.findById(activity).orElseThrow();
        var start = event.getStartTime();
        var end = event.getEndTime();
        call(admin, "PUT", path, activityBody(facility, end, start, 10), 400);
        call(admin, "PUT", path, activityBody(facility, start, end, 1), 409);
        call(admin, "PUT", path, activityBody(secondHost().getId(), start, end, 10), 409);
        call(admin, "PUT", path, activityBody(facility, start.plusMinutes(5), end, 10), 409);
        call(admin, "PUT", path, activityBody(facility, start, end.plusMinutes(5), 10), 409);
        var saved = call(alice, "GET", path, null, 200);
        assertEquals(facility, saved.get("facilityId").asLong());
        assertEquals(10L, saved.get("capacity").asLong());
        assertEquals(2L, saved.get("registeredParticipants").asLong());
        assertEquals("CONFIRMED", call(alice, "GET", "registrations/" + first, null, 200)
                .get("status").asString());
    }

    @Test
    void updateEnforcesStaffAccessDatesHostCapacityAndScheduleConflicts() throws Exception {
        String admin = sign(claims("admin", "ADMIN"), signingKey);
        String path = "activities/" + activity;
        var event = activities.findById(activity).orElseThrow();
        var start = event.getStartTime();
        var end = event.getEndTime();
        String valid = activityBody(facility, start, end, 10);
        call(alice, "PUT", path, valid, 403);
        call(admin, "PUT", "activities/" + Long.MAX_VALUE, valid, 404);
        call(admin, "PUT", path, activityBody(Long.MAX_VALUE, start, end, 10), 404);
        call(admin, "PUT", path, activityBody(facility, end, start, 10), 400);
        call(admin, "PUT", path, activityBody(facility, start.minusDays(5), end, 10), 400);
        call(admin, "PUT", path, activityBody(facility, start, end, 21), 409);
        var closed = secondHost();
        closed.setStatus(FacilityStatus.INACTIVE);
        facilities.save(closed);
        call(admin, "PUT", path, activityBody(closed.getId(), start, end, 10), 409);
        var interval = slots.findById(slot).orElseThrow();
        call(admin, "PUT", path, activityBody(facility, interval.getStartTime(), interval.getEndTime(), 10), 409);
        activities.save(CommunityActivity.builder().facility(facilities.findById(facility).orElseThrow())
                .status(ActivityStatus.DRAFT).organizerId("staff").capacity(10).title("Other")
                .startTime(end).endTime(end.plusHours(2)).build());
        call(admin, "PUT", path, activityBody(facility, start, end.plusMinutes(1), 10), 409);
        call(admin, "PUT", path, valid, 200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ONGOING", "COMPLETED", "CANCELLED"})
    void rejectsEditingNonEditableStates(String state) throws Exception {
        var event = activities.findById(activity).orElseThrow();
        setActivityStatus(ActivityStatus.valueOf(state));
        call(sign(claims("admin", "ADMIN"), signingKey), "PUT", "activities/" + activity,
                activityBody(facility, event.getStartTime(), event.getEndTime(), 10), 409);
        var unchanged = activities.findById(activity).orElseThrow();
        assertEquals(state, unchanged.getStatus().name());
        assertEquals("Reading", unchanged.getTitle());
    }

    private String reservationFields() {
        return "\"slotId\":" + slot + ",\"numberOfParticipants\":1";
    }

    private String registrationFields() {
        return "\"activityId\":" + activity;
    }

    private String eligibilityPath() {
        return "reviews/facility/" + facility + "?eligibility=true";
    }

    private void recordAttendance(boolean attended) throws Exception {
        long registration = create("registrations", registrationFields());
        setActivityStatus(ActivityStatus.COMPLETED);
        call(sign(claims("agent", "MUNICIPAL_AGENT"), signingKey), "PATCH",
                "registrations/" + registration + "/attendance?attended=" + attended, null, 200);
    }

    @Test
    void eligibilityRequiresPersonalUseOfThisFacility() throws Exception {
        var denied = call(alice, "GET", eligibilityPath(), null, 200);
        assertFalse(denied.get("eligible").asBoolean());
        assertFalse(denied.get("alreadyReviewed").asBoolean());
        assertTrue(call(alice, "POST", "reviews", "{" + reviewFields() + "}", 403)
                .get("detail").asString().contains("attend"));
        recordAttendance(true);
        assertTrue(call(alice, "GET", eligibilityPath(), null, 200).get("eligible").asBoolean());
        call(alice, "POST", "reviews", "{\"facilityId\":" + secondHost().getId() + ",\"rating\":4}", 403);
        long id = create("reviews", reviewFields());
        var own = call(alice, "GET", eligibilityPath(), null, 200);
        assertFalse(own.get("eligible").asBoolean());
        assertTrue(own.get("alreadyReviewed").asBoolean());
        assertEquals(id, own.get("reviewId").asLong());
        call(alice, "POST", "reviews", "{" + reviewFields() + "}", 409);
        var other = call(bob, "GET", eligibilityPath(), null, 200);
        assertFalse(other.get("eligible").asBoolean());
        assertFalse(other.get("alreadyReviewed").asBoolean());
        assertTrue(!other.has("reviewId") || other.get("reviewId").isNull());
        call(bob, "POST", "reviews", "{" + reviewFields() + "}", 403);
        call(null, "GET", eligibilityPath(), null, 401);
        call(alice, "GET", "reviews/facility/" + Long.MAX_VALUE + "?eligibility=true", null, 404);
    }

    @Test
    void completedReservationAlonePermitsReview() throws Exception {
        String staff = sign(claims("staff", "ADMIN"), signingKey);
        String path = "reservations/" + create("reservations", reservationFields());
        call(staff, "PATCH", path + "/approve", null, 200);
        call(alice, "POST", "reviews", "{" + reviewFields() + "}", 403);
        var booked = slots.findById(slot).orElseThrow();
        booked.setStartTime(LocalDateTime.now().minusHours(2));
        booked.setEndTime(LocalDateTime.now().minusHours(1));
        slots.save(booked);
        call(staff, "PATCH", path + "/complete", null, 200);
        assertTrue(call(alice, "GET", eligibilityPath(), null, 200).get("eligible").asBoolean());
        create("reviews", reviewFields());
    }

    @Test
    void pendingCancelledRejectedAndAbsentRecordsDoNotQualify() throws Exception {
        String body = "{" + reviewFields() + "}";
        String reason = "{\"reason\":\"Unavailable\"}";
        long pending = create("reservations", reservationFields());
        call(alice, "POST", "reviews", body, 403);
        call(alice, "PATCH", "reservations/" + pending + "/cancel", reason, 200);
        call(alice, "POST", "reviews", body, 403);
        long rejected = create("reservations", reservationFields());
        call(sign(claims("admin", "ADMIN"), signingKey), "PATCH",
                "reservations/" + rejected + "/reject", reason, 200);
        call(alice, "POST", "reviews", body, 403);
        long confirmed = create("registrations", registrationFields());
        call(alice, "POST", "reviews", body, 403);
        call(alice, "PATCH", "registrations/" + confirmed + "/cancel", null, 200);
        call(alice, "POST", "reviews", body, 403);
        recordAttendance(false);
        call(alice, "POST", "reviews", body, 403);
        assertFalse(call(alice, "GET", eligibilityPath(), null, 200).get("eligible").asBoolean());
    }

    @Test
    void reviewValidationAndAggregateChanges() throws Exception {
        var secondRegistration = call(bob, "POST", "registrations", "{" + registrationFields() + "}", 201);
        recordAttendance(true);
        call(sign(claims("agent", "MUNICIPAL_AGENT"), signingKey), "PATCH",
                "registrations/" + secondRegistration.get("id").asLong() + "/attendance?attended=true", null, 200);
        String prefix = "{\"facilityId\":" + facility + ",";
        String average = "reviews/facility/" + facility + "/average";
        for (String invalid : List.of("\"rating\":0", "\"rating\":6", "\"rating\":3.5",
                "\"rating\":null", "\"rating\":4,\"comment\":\"" + "x".repeat(2001) + "\"")) {
            call(alice, "POST", "reviews", prefix + invalid + "}", 400);
        }
        String item = "reviews/" + create("reviews", reviewFields());
        call(alice, "PUT", item, "{\"rating\":2.5}", 400);
        assertEquals(4.0, call(bob, "GET", average, null, 200).get("averageRating").asDouble());
        call(alice, "PUT", item, "{\"rating\":1}", 200);
        var second = call(bob, "POST", "reviews", "{" + reviewFields() + "}", 201);
        var changed = call(bob, "GET", average, null, 200);
        assertEquals(2L, changed.get("totalReviews").asLong());
        assertEquals(2.5, changed.get("averageRating").asDouble());
        call(bob, "DELETE", "reviews/" + second.get("id").asLong(), null, 204);
        var single = call(alice, "GET", average, null, 200);
        assertEquals(1L, single.get("totalReviews").asLong());
        assertEquals(1.0, single.get("averageRating").asDouble());
        call(alice, "DELETE", item, null, 204);
        var empty = call(bob, "GET", average, null, 200);
        assertEquals(0L, empty.get("totalReviews").asLong());
        assertTrue(empty.get("averageRating").isNull());
        assertTrue(call(alice, "GET", eligibilityPath(), null, 200).get("eligible").asBoolean());
    }

    private String reviewFields() {
        return "\"facilityId\":" + facility + ",\"rating\":4";
    }

    @Test
    void requiresSignedAccessTokensForDirectRequests() throws Exception {
        String path = "facilities/status/ACTIVE";
        call(null, "GET", path, null, 401);
        call(null, "POST", "reservations", "{}", 401);
        call("malformed", "GET", path, null, 401);
        call(sign(claims("alice", "ADMIN"), new RSAKeyGenerator(2048).generate()), "GET", path, null, 401);
        for (var bad : List.of(claims("alice", "ADMIN").issuer(issuer + "-other"),
                claims("alice", "ADMIN").expirationTime(Date.from(Instant.now().minusSeconds(300))),
                claims("alice", "ADMIN").expirationTime(null), claims(" ", "ADMIN"),
                claims("alice", "ADMIN").claim("typ", "ID"),
                claims("alice", "ADMIN").claim("azp", "unrelated"))) {
            call(sign(bad, signingKey), "GET", path, null, 401);
        }
        for (String role : List.of("TECHNICIAN", "unknown")) {
            call(sign(claims("other", role), signingKey), "GET", path, null, 403);
        }
        call(alice, "GET", path, null, 200);
    }

    @Test
    void rejectsSuppliedForeignSubjects() throws Exception {
        String forged = "{\"citizenId\":\"bob\",";
        call(alice, "POST", "reservations", forged + reservationFields() + "}", 403);
        call(alice, "POST", "registrations", forged + registrationFields() + "}", 403);
        call(alice, "POST", "reviews", forged + reviewFields() + "}", 403);
        recordAttendance(true);
        create("reviews", "\"citizenId\":\"alice\"," + reviewFields());
    }

    private void checkReads(String resource, long id) throws Exception {
        String item = resource + "/" + id;
        call(bob, "GET", item, null, 403);
        call(bob, "GET", resource + "/citizen/alice", null, 403);
        call(alice, "GET", resource, null, 403);
        assertEquals(id, call(alice, "GET", item, null, 200).get("id").asLong());
        assertFalse(call(alice, "GET", resource + "/citizen/alice", null, 200).isEmpty());
    }

    @Test
    void protectsPrivateRecordsAndAllowsOwnerCancellation() throws Exception {
        long reservation = create("reservations", reservationFields());
        long registration = create("registrations", registrationFields());
        checkReads("reservations", reservation);
        checkReads("registrations", registration);
        String cancel = "reservations/" + reservation + "/cancel";
        String leave = "registrations/" + registration + "/cancel";
        String reason = "{\"reason\":\"schedule\"}";
        call(bob, "PATCH", cancel, reason, 403);
        call(bob, "PATCH", leave, null, 403);
        call(alice, "PATCH", cancel, "{}", 400);
        assertEquals("CANCELLED", call(alice, "PATCH", cancel, reason, 200).get("status").asString());
        assertEquals("CANCELLED", call(alice, "PATCH", leave, null, 200).get("status").asString());
        call(alice, "PATCH", leave, null, 409);
    }

    @Test
    void separatesAnonymousReviewDisplayFromOwnerOperations() throws Exception {
        recordAttendance(true);
        long review = create("reviews", reviewFields());
        checkReads("reviews", review);
        String item = "reviews/" + review;
        String update = "{\"rating\":5,\"comment\":\"Excellent\"}";
        call(bob, "PUT", item, update, 403);
        call(bob, "DELETE", item, null, 403);
        call(alice, "PUT", item, update, 200);
        String list = "reviews/facility/" + facility;
        var visible = call(bob, "GET", list, null, 200).get(0);
        assertFalse(visible.has("citizenId"));
        assertEquals("Excellent", visible.get("comment").asString());
        assertEquals(5, call(bob, "GET", list + "/average", null, 200).get("averageRating").asDouble());
        call(alice, "DELETE", item, null, 204);
        call(alice, "GET", item, null, 404);
    }

    @Test
    void deniesStaffActionsEvenToTheOwner() throws Exception {
        long reservation = create("reservations", reservationFields());
        long registration = create("registrations", registrationFields());
        for (String path : List.of("activities", "slots", "facilities", "facilities/status/CLOSED",
                "registrations/activity/" + activity, "reservations/facility/" + facility,
                "reservations/status/PENDING", "slots/facility/" + facility)) {
            call(alice, "GET", path, null, 403);
        }
        for (String action : List.of("approve", "reject", "complete")) {
            call(alice, "PATCH", "reservations/" + reservation + "/" + action,
                    "{\"reason\":\"test\"}", 403);
        }
        call(alice, "PATCH", "registrations/" + registration + "/attendance?attended=true", null, 403);
        call(alice, "PATCH", "activities/" + activity + "/status?status=CANCELLED", null, 403);
        call(alice, "DELETE", "facilities/" + facility, null, 403);
        call(alice, "GET", "activities/" + activity, null, 200);
        call(alice, "GET", "slots/facility/" + facility + "/available", null, 200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "MUNICIPAL_AGENT"})
    void staffManageAnotherUsersRecords(String role) throws Exception {
        String staff = sign(claims("staff", role), signingKey);
        long reservation = create("reservations", reservationFields());
        long registration = create("registrations", registrationFields());
        for (String resource : List.of("reservations", "registrations", "reviews")) {
            call(staff, "GET", resource, null, 200);
            call(staff, "GET", resource + "/citizen/alice", null, 200);
        }
        String item = "reservations/" + reservation;
        call(staff, "PATCH", item + "/approve", null, 200);
        call(staff, "PATCH", item + "/complete", null, 409);
        var booked = slots.findById(slot).orElseThrow();
        booked.setStartTime(LocalDateTime.now().minusHours(2));
        booked.setEndTime(LocalDateTime.now().minusHours(1));
        slots.save(booked);
        call(staff, "PATCH", item + "/complete", null, 200);

        var event = activities.findById(activity).orElseThrow();
        event.setStatus(ActivityStatus.COMPLETED);
        activities.save(event);
        call(staff, "PATCH", "registrations/" + registration + "/attendance?attended=true", null, 200);
        long review = create("reviews", reviewFields());
        call(staff, "DELETE", "reviews/" + review, null, 204);
        call(staff, "DELETE", "facilities/" + facility, null, 204);
        call(alice, "GET", "facilities/" + facility, null, 404);
        call(alice, "GET", "activities/" + activity, null, 404);
        call(staff, "GET", "activities/" + activity, null, 200);
    }
}
