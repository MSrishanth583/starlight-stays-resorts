package com.starlight.eureka;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class EurekaServerConfigurationTest {
    @Test
    void applicationEnablesEurekaServer() {
        assertTrue(EurekaServerApplication.class.isAnnotationPresent(EnableEurekaServer.class));
    }

    @Test
    void serverUsesRenderPortAndDoesNotRegisterAsItsOwnClient() throws IOException {
        Properties properties = new Properties();
        try (var input = new ClassPathResource("application.properties").getInputStream()) {
            properties.load(input);
        }

        assertEquals("${PORT:8761}", properties.getProperty("server.port"));
        assertEquals("false", properties.getProperty("eureka.client.register-with-eureka"));
        assertEquals("false", properties.getProperty("eureka.client.fetch-registry"));
    }
}
