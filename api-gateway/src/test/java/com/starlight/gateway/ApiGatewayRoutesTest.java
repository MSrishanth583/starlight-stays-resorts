package com.starlight.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiGatewayRoutesTest {
    @Test
    void configuresBusinessAndOpenApiRoutesForEveryService() throws IOException {
        String yaml;
        try (var input = new ClassPathResource("application.yml").getInputStream()) {
            yaml = StreamUtils.copyToString(input, StandardCharsets.UTF_8);
        }

        for (String route : new String[]{"user-service", "property-service", "room-service", "booking-service"}) {
            assertTrue(yaml.contains("id: " + route));
            assertTrue(yaml.contains("id: " + route + "-openapi"));
        }
    }
}
