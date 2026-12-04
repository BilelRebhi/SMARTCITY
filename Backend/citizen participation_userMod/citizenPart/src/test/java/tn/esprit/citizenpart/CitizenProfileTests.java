package tn.esprit.citizenpart;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:citizen-profile-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "MS1_SWAGGER_ENABLED=true"
})
class CitizenProfileTests {

    private static final String PROFILES = "/api/citizens";
    private static final String PROFILE = """
            {"fullName":"Test Citizen","email":"citizen@example.test","neighborhood":"Centre"}
            """;

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder decoder;

    @Test
    void swaggerDocumentsTheProtectedCitizenApi() throws Exception {
        assertEquals(200, request("GET", "/swagger-ui/index.html", null, null).statusCode());
        HttpResponse<String> docs = request("GET", "/v3/api-docs", null, null);
        assertEquals(200, docs.statusCode());
        assertTrue(docs.body().contains("/api/citizens"));
        assertTrue(docs.body().contains("\"scheme\":\"bearer\""));
    }

    @Test
    void requiresAuthenticationAndKeepsProfilesPrivate() throws Exception {
        when(decoder.decode("owner-token")).thenReturn(token("owner-token", "owner-subject"));
        when(decoder.decode("other-token")).thenReturn(token("other-token", "other-subject"));
        when(decoder.decode("invalid-token")).thenThrow(new BadJwtException("Invalid token"));

        assertEquals(401, request("POST", PROFILES, null, PROFILE).statusCode());
        assertEquals(401, request("POST", PROFILES, "invalid-token", PROFILE).statusCode());
        assertEquals(400, request("POST", PROFILES, "owner-token", "{}").statusCode());

        HttpResponse<String> created = request("POST", PROFILES, "owner-token", PROFILE);
        assertEquals(201, created.statusCode());
        String location = created.headers().firstValue("Location").orElseThrow();
        assertFalse(created.body().contains("owner-subject"));
        assertEquals(409, request("POST", PROFILES, "owner-token", PROFILE).statusCode());
        assertEquals(200, request("GET", location, "owner-token", null).statusCode());
        assertEquals(404, request("GET", location, "other-token", null).statusCode());
        assertEquals(404, request("PUT", location, "other-token", PROFILE).statusCode());

        String updatedProfile = """
                {"fullName":"Updated Citizen","email":"updated@example.test"}
                """;
        assertEquals(200, request("PUT", location, "owner-token", updatedProfile).statusCode());
        HttpResponse<String> updated = request("GET", location, "owner-token", null);
        assertEquals(200, updated.statusCode());
        assertTrue(updated.body().contains("updated@example.test"));
        assertFalse(updated.body().contains("Centre"));
    }

    private Jwt token(String token, String subject) {
        return Jwt.withTokenValue(token).header("alg", "RS256").subject(subject).build();
    }

    private HttpResponse<String> request(String method, String path, String bearer, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (bearer != null) {
            request.header("Authorization", "Bearer " + bearer);
        }
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
