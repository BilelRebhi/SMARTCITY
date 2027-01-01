package com.awd.apigateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
class ApiGatewayApplicationTests {
    private static final Map<String, HttpServer> backends = new HashMap<>();

    @DynamicPropertySource
    static void configureBackends(DynamicPropertyRegistry registry) throws IOException {
        for (String service : List.of("citizens", "incidents", "smart-places", "ecocity", "events", "municipal", "mobility", "relink")) {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            backends.put(service, server);
            server.createContext("/", exchange -> {
                try (exchange) {
                    exchange.getResponseHeaders().add("X-Test-Service", service);
                    exchange.getResponseHeaders().add("X-Test-Path", exchange.getRequestURI().toString());
                    boolean forwarded = "Bearer valid".equals(exchange.getRequestHeaders().getFirst("Authorization"));
                    exchange.sendResponseHeaders(forwarded ? 200 : 401, -1);
                }
            });
            server.start();
            registry.add("services." + service, () -> "http://127.0.0.1:" + server.getAddress().getPort());
        }
    }

    @AfterAll
    static void stopBackends() {
        backends.values().forEach(server -> server.stop(0));
    }

    @LocalServerPort
    int port;

    @MockitoBean
    ReactiveJwtDecoder decoder;

    private int get(String path, String token) throws Exception {
        return request(path, token).statusCode();
    }

    private HttpResponse<Void> request(String path, String token) throws Exception {
        return request(path, token, "GET");
    }

    private HttpResponse<Void> request(String path, String token, String method) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.discarding());
    }

    @Test
    void routesAuthenticatedRequestsAndForwardsBearerToken() throws Exception {
        when(decoder.decode("valid")).thenReturn(Mono.just(Jwt.withTokenValue("valid")
                .header("alg", "RS256").subject("admin")
                .claim("realm_access", Map.of("roles", List.of("ADMIN"))).build()));
        checkRoute("citizens", "/api/citizens");
        checkRoute("citizens", "/api/citizens/12");
        checkRoute("events", "/api/events/health");
        checkRoute("municipal", "/api/municipal/services");
        checkRoute("mobility", "/api/mobility/roads");
        checkRoute("mobility", "/api/mobility/traffic/1");
        checkRoute("ecocity", "/api/ecocity/zones");
        checkRoute("relink", "/api/relink/items");
        checkRoute("smart-places", "/api/smartPlaces");
        checkRoute("smart-places", "/api/smartPlaces/facilities");
        for (String path : List.of("incidents", "incidents/3?details=true", "media/phone",
                "interventions", "notifications", "push", "confirmations", "technicians", "work-orders")) {
            checkRoute("incidents", "/api/" + path);
        }
    }

    @Test
    void enforcesRealmRolesBeforeForwarding() throws Exception {
        for (String role : List.of("ADMIN", "MUNICIPAL_AGENT", "CITIZEN", "TECHNICIAN", "offline_access")) {
            when(decoder.decode("valid")).thenReturn(Mono.just(Jwt.withTokenValue("valid")
                    .header("alg","RS256").subject("tester")
                    .claim("resource_access", Map.of("gateway", Map.of("roles", List.of("ADMIN"))))
                    .claim("realm_access", Map.of("roles", List.of(role))).build()));
            boolean staff = role.equals("ADMIN") || role.equals("MUNICIPAL_AGENT");
            boolean citizen = role.equals("ADMIN") || role.equals("CITIZEN");
            assertEquals(staff ? 200 : 403, request("/api/events", "valid", "POST").statusCode(), role);
            assertEquals(staff ? 200 : 403, request("/api/municipal/applications/1/status", "valid", "PATCH").statusCode(), role);
            assertEquals(citizen ? 200 : 403, request("/api/municipal/applications", "valid", "POST").statusCode(), role);
            assertEquals(role.equals("TECHNICIAN") ? 200 : 403, request("/api/interventions/start", "valid", "POST").statusCode(), role);
            assertEquals(staff ? 200 : 403, request("/api/ecocity/zones", "valid", "POST").statusCode(), role);
            assertEquals(role.equals("ADMIN") ? 200 : 403, request("/api/ecocity/zones/1", "valid", "DELETE").statusCode(), role);
        }
    }

    private void checkRoute(String service, String path) throws Exception {
        assertEquals(401, get(path, null), path);
        var response = request(path, "valid");
        assertEquals(200, response.statusCode(), path);
        assertEquals(service, response.headers().firstValue("X-Test-Service").orElseThrow());
        String expected = path.replaceFirst("^/api/(mobility|ecocity|relink)/", "/api/");
        assertEquals(expected, response.headers().firstValue("X-Test-Path").orElseThrow());
    }

    @Test
    void servesMicroserviceDocumentationWithoutToken() throws Exception {
        var docs = request("/ecocity/v3/api-docs", null);
        assertEquals("ecocity", docs.headers().firstValue("X-Test-Service").orElseThrow());
        assertEquals("/v3/api-docs", docs.headers().firstValue("X-Test-Path").orElseThrow());

        var swaggerConfig = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/v3/api-docs/swagger-config")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, swaggerConfig.statusCode());
        org.junit.jupiter.api.Assertions.assertTrue(swaggerConfig.body().contains("/ecocity/v3/api-docs"),
                swaggerConfig.body());
        org.junit.jupiter.api.Assertions.assertNotEquals(401, get("/swagger-ui.html", null));
    }

    @Test
    void protectsRoutesAndLeavesEurekaPublic() throws Exception {
        assertEquals(401, get("/api/smartPlaces", null));
        assertEquals(404, get("/eureka/unmapped", null));
    }

    @Test
    void onlyValidatedTokensReachRouting() throws Exception {
        when(decoder.decode("invalid")).thenReturn(Mono.error(
                new org.springframework.security.oauth2.jwt.BadJwtException("Invalid token")));
        when(decoder.decode("valid")).thenReturn(Mono.just(Jwt.withTokenValue("valid")
                .header("alg", "RS256").subject("gateway").build()));
        assertEquals(401, get("/unmapped", "invalid"));
        assertEquals(404, get("/unmapped", "valid"));
    }

}
