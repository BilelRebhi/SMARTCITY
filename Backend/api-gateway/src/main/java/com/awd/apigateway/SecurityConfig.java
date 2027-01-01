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
                        .pathMatchers(POST, "/api/events/*/registrations", "/api/municipal/applications",
                                "/api/incidents", "/api/incidents/*/support", "/api/incidents/*/photos",
                                "/api/confirmations", "/api/smartPlaces/*/reservations").hasAnyRole(PUBLIC_USERS)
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
                        .pathMatchers(POST, "/api/mobility/reports").hasRole("CITIZEN")
                        .pathMatchers(POST, "/api/mobility/reports/*/review").hasRole("MUNICIPAL_AGENT")
                        .pathMatchers(POST, "/api/mobility/reports/*/work").hasRole("TECHNICIAN")
                        .pathMatchers(POST, "/api/mobility/navigation", "/api/mobility/feedbacks").hasAnyRole(MEMBERS)
                        .pathMatchers(GET, "/api/**").hasAnyRole(MEMBERS)
                        .pathMatchers(DELETE, "/api/ecocity/**").hasRole("ADMIN")
                        .pathMatchers("/api/incidents/**", "/api/ecocity/**", "/api/smartPlaces/**", "/api/mobility/**").hasAnyRole(STAFF)
                        .pathMatchers("/api/**").hasAnyRole(MEMBERS)
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }
}
