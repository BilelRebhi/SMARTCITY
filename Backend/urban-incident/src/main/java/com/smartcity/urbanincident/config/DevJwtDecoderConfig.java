package com.smartcity.urbanincident.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Instant;

/**
 * Fallback JwtDecoder for local Swagger demos (app.security.enabled=false).
 * Without it, Spring eagerly tries to discover the Keycloak issuer at startup
 * and the app cannot boot when the Keycloak server is not running.
 * When security is enabled, the decoder auto-configured from
 * spring.security.oauth2.resourceserver.jwt.issuer-uri is used instead -
 * the Keycloak configuration itself is unchanged.
 */
@Configuration
@ConditionalOnProperty(value = "app.security.enabled", havingValue = "false", matchIfMissing = true)
public class DevJwtDecoderConfig {

    @Bean
    public JwtDecoder jwtDecoder() {
        return token -> {
            throw new JwtException("JWT validation is disabled in dev mode (app.security.enabled=false)");
        };
    }

    /** Helper kept for clarity/debugging in dev mode. */
    static Jwt devToken() {
        return Jwt.withTokenValue("dev")
                .header("alg", "none")
                .claim("sub", "swagger-demo")
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
    }
}
