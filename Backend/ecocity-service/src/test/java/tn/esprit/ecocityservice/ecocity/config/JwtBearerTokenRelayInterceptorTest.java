package tn.esprit.ecocityservice.ecocity.config;

import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwtBearerTokenRelayInterceptorTest {

    private final JwtBearerTokenRelayInterceptor interceptor = new JwtBearerTokenRelayInterceptor();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void forwardsAuthenticatedCallersBearerToken() {
        Jwt jwt = Jwt.withTokenValue("caller-token")
                .header("alg", "none")
                .subject("citizen-subject")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        RequestTemplate request = new RequestTemplate();

        interceptor.apply(request);

        var authorization = request.headers().get(HttpHeaders.AUTHORIZATION);
        assertNotNull(authorization);
        assertEquals(1, authorization.size());
        assertEquals("Bearer caller-token", authorization.iterator().next());
    }

    @Test
    void doesNotAddAuthorizationHeaderWithoutJwtAuthentication() {
        RequestTemplate request = new RequestTemplate();

        interceptor.apply(request);

        assertFalse(request.headers().containsKey(HttpHeaders.AUTHORIZATION));
    }
}
