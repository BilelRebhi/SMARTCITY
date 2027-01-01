package com.awd.apigateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import reactor.core.publisher.Flux;
import static org.springframework.http.HttpMethod.*;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {
    private static final String[] STAFF = {"ADMIN", "MUNICIPAL_AGENT"};
    private static final String PLACES = "/api/smartPlaces";
    private static final String[] PLACES_USERS = {"CITIZEN", "ADMIN", "MUNICIPAL_AGENT"};
    private static final String[] PUBLIC_USERS = {"CITIZEN", "ADMIN"};
    private static final String[] OPERATIONS = {"ADMIN", "MUNICIPAL_AGENT", "TECHNICIAN"};
    private static final String[] MEMBERS = {"CITIZEN", "ADMIN", "MUNICIPAL_AGENT", "TECHNICIAN"};

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        var converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            if (!(jwt.getClaims().get("realm_access") instanceof Map<?, ?> realm)
                    || !(realm.get("roles") instanceof Collection<?> roles)) return Flux.empty();
            return Flux.fromIterable(List.of(MEMBERS)).filter(roles::contains)
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role));
        });
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**").permitAll()
                        // Match before the general GET rule. Smart Places verifies the stored owner.
                        .pathMatchers(GET,
                                PLACES + "/facilities/status/ACTIVE", PLACES + "/facilities/{id:[0-9]+}",
                                PLACES + "/slots/facility/*/available",
                                PLACES + "/activities/upcoming", PLACES + "/activities/{id:[0-9]+}",
                                PLACES + "/registrations/activity/*/remaining",
                                PLACES + "/reviews/facility/*", PLACES + "/reviews/facility/*/average",
                                PLACES + "/reservations/{id:[0-9]+}", PLACES + "/reservations/citizen/*",
                                PLACES + "/registrations/{id:[0-9]+}", PLACES + "/registrations/citizen/*",
                                PLACES + "/reviews/{id:[0-9]+}", PLACES + "/reviews/citizen/*")
                                .hasAnyRole(PLACES_USERS)
                        .pathMatchers(POST, PLACES + "/reservations", PLACES + "/registrations",
                                PLACES + "/reviews").hasAnyRole(PLACES_USERS)
                        .pathMatchers(PATCH, PLACES + "/reservations/*/cancel",
                                PLACES + "/registrations/*/cancel").hasAnyRole(PLACES_USERS)
                        .pathMatchers(PUT, PLACES + "/reviews/{id:[0-9]+}").hasAnyRole(PLACES_USERS)
                        .pathMatchers(DELETE, PLACES + "/reviews/{id:[0-9]+}").hasAnyRole(PLACES_USERS)
                        .pathMatchers(PLACES, PLACES + "/**").hasAnyRole(STAFF)
                        .pathMatchers(POST, "/api/events/*/registrations", "/api/municipal/applications",
                                "/api/incidents", "/api/incidents/*/support", "/api/incidents/*/photos",
                                "/api/confirmations").hasAnyRole(PUBLIC_USERS)
                        .pathMatchers(GET, "/api/events/*/registrations", "/api/events/students/**",
                                "/api/incidents/queue/agent", "/api/incidents/stats").hasAnyRole(STAFF)
                        .pathMatchers("/api/incidents/queue/admin").hasRole("ADMIN")
                        .pathMatchers(GET, "/api/events/**", "/api/municipal/**").hasAnyRole("ADMIN","CITIZEN","MUNICIPAL_AGENT")
                        .pathMatchers("/api/events/**", "/api/municipal/**").hasAnyRole(STAFF)
                        .pathMatchers(GET, "/api/interventions/**", "/api/work-orders/**",
                                "/api/technicians/**").hasAnyRole(OPERATIONS)
                        .pathMatchers("/api/interventions/**").hasRole("TECHNICIAN")
                        .pathMatchers(PATCH, "/api/technicians/*/availability", "/api/technicians/*/duty-status").hasAnyRole(OPERATIONS)
                        .pathMatchers("/api/work-orders/**", "/api/technicians/**").hasAnyRole(STAFF)
                        .pathMatchers(POST, "/api/mobility/navigation", "/api/mobility/feedbacks").hasAnyRole(MEMBERS)
                        .pathMatchers(GET, "/api/**").hasAnyRole(MEMBERS)
                        .pathMatchers(DELETE, "/api/ecocity/**").hasRole("ADMIN")
                        .pathMatchers("/api/incidents/**", "/api/ecocity/**", "/api/mobility/**").hasAnyRole(STAFF)
                        .pathMatchers("/api/**").hasAnyRole(MEMBERS)
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }
}
