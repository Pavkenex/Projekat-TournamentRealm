package com.gamehub.apigateway.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class GatewayRouteTest {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void shouldExposeConfiguredServiceRoutes() {
        List<Route> routes = routeLocator.getRoutes().collectList().block();

        assertThat(routes).isNotNull();
        assertThat(routes).extracting(Route::getId)
                .contains("player-service-route", "tournament-service-route", "reward-service-route");
        assertThat(routes).extracting(route -> route.getUri().toString())
                .contains("lb://player-service", "lb://tournament-service", "lb://reward-service");
    }
}
