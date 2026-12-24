package com.awd.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

@SpringBootTest(properties = "eureka.client.enabled=false")
class ApiGatewayApplicationTests {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void contextLoads() {
    }

    @Test
    void relinkRouteUsesItsOwnGatewayPrefix() {
        Route route = routeLocator.getRoutes()
                .filter(candidate -> candidate.getId().equals("relink-service"))
                .blockFirst();

        org.junit.jupiter.api.Assertions.assertNotNull(route);
        org.junit.jupiter.api.Assertions.assertTrue(Mono.from(route.getPredicate().apply(
                MockServerWebExchange.from(MockServerHttpRequest.get("/api/relink/reports").build()))).block());
        org.junit.jupiter.api.Assertions.assertFalse(Mono.from(route.getPredicate().apply(
                MockServerWebExchange.from(MockServerHttpRequest.get("/api/notifications").build()))).block());

        AtomicReference<String> rewrittenPath = new AtomicReference<>();
        GatewayFilterChain chain = exchange -> {
            rewrittenPath.set(exchange.getRequest().getURI().getRawPath());
            return Mono.empty();
        };
        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/relink/reports").build());
        route.getFilters().get(0).filter(exchange, chain).block();

        org.junit.jupiter.api.Assertions.assertEquals("/api/reports", rewrittenPath.get());
    }

}
