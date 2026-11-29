package com.starlight.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApiGatewayApplicationTests {

    @Autowired
    private RouteLocator routeLocator;

    @Autowired
    private Environment environment;

    @Test
    void contextLoadsAndRoutesAreConfigured() {
        assertThat(environment.getProperty("spring.application.name")).isEqualTo("api-gateway");

        List<Route> routes = routeLocator.getRoutes().collectList().block();
        assertThat(routes).isNotNull();
        assertThat(routes).extracting(Route::getId).contains(
                "user-service",
                "room-service",
                "booking-service",
                "property-service",
                "user-service-docs",
                "property-service-docs",
                "room-service-docs",
                "booking-service-docs"
        );
        assertThat(routes)
                .filteredOn(r -> "user-service".equals(r.getId()))
                .first()
                .satisfies(r -> assertThat(r.getUri().toString()).isEqualTo("lb://USER-SERVICE"));
        assertThat(routes)
                .filteredOn(r -> "booking-service".equals(r.getId()))
                .first()
                .satisfies(r -> assertThat(r.getUri().toString()).isEqualTo("lb://BOOKING-SERVICE"));
    }
}
