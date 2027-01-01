package com.awd.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder, Environment env) {
        return builder.routes()
                .route("citizen-participation", r -> r.path("/api/citizens/**")
                        .uri(env.getRequiredProperty("services.citizens")))
                .route("urban-incident", r -> r.path(
                        "/api/incidents/**", "/api/interventions/**", "/api/media/**",
                        "/api/notifications/**", "/api/push/**", "/api/confirmations/**",
                        "/api/technicians/**", "/api/work-orders/**")
                        .uri(env.getRequiredProperty("services.incidents")))
                .route("smart-mobility-service", r -> r.path("/api/mobility/**")
                        .filters(f -> f.rewritePath("/api/mobility/(?<resource>.*)", "/api/${resource}"))
                        .uri(env.getRequiredProperty("services.mobility")))
                .route("ecocity-service", r -> r.path("/api/ecocity/**")
                        .filters(f -> f.rewritePath("/api/ecocity/(?<resource>.*)", "/api/${resource}"))
                        .uri(env.getRequiredProperty("services.ecocity")))
                .route("ecocity-service-docs", r -> r.path("/ecocity/v3/api-docs")
                        .filters(f -> f.rewritePath("/ecocity/v3/api-docs", "/v3/api-docs"))
                        .uri(env.getRequiredProperty("services.ecocity")))
                .route("event-service", r -> r.path("/api/events/**")
                        .uri(env.getRequiredProperty("services.events")))
                .route("municipal", r -> r.path("/api/municipal/**")
                        .uri(env.getRequiredProperty("services.municipal")))
                .route("smart-places-service", r -> r
                        .path("/api/smartPlaces", "/api/smartPlaces/**")
                        .uri(env.getRequiredProperty("services.smart-places")))
                .route("relink-service", r -> r.path("/api/relink/**")
                        .filters(f -> f.rewritePath("/api/relink/(?<resource>.*)", "/api/${resource}"))
                        .uri(env.getRequiredProperty("services.relink")))
                .build();
    }
}
