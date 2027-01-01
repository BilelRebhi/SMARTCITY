package com.urbanpulse.smartplacesservice.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private static final List<String> ROLES = List.of("ADMIN", "MUNICIPAL_AGENT", "CITIZEN");

    @Bean
    JwtDecoder placesDecoder(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(
                issuer + "/protocol/openid-connect/certs").build();
        // The realm has no Smart Places audience mapper. Accept access tokens from the existing UI/gateway.
        OAuth2TokenValidator<Jwt> identity = jwt -> {
            String subject = jwt.getSubject();
            Object client = jwt.getClaims().get("azp");
            if (subject == null || subject.isBlank() || subject.length() > 255 || jwt.getExpiresAt() == null
                    || !"Bearer".equals(jwt.getClaims().get("typ"))
                    || !("smartcity-web".equals(client) || "gateway".equals(client))) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
            }
            return OAuth2TokenValidatorResult.success();
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer), identity));
        return decoder;
    }

    @Bean
    SecurityFilterChain placesSecurity(HttpSecurity http) throws Exception {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            if (!(jwt.getClaims().get("realm_access") instanceof Map<?, ?> realm)
                    || !(realm.get("roles") instanceof Collection<?> roles)) return List.of();
            return ROLES.stream().filter(roles::contains)
                    .<org.springframework.security.core.GrantedAuthority>map(
                            role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
        });
        return http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/smartPlaces/**"))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/smartPlaces/**").hasAnyRole(ROLES.toArray(String[]::new))
                        .anyRequest().denyAll())
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }
}
