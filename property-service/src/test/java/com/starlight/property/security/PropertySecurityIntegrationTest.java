package com.starlight.property.security;

import com.starlight.property.entity.Property;
import com.starlight.property.repository.PropertyRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PropertySecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PropertyRepository repo;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    void setUp() {
        repo.deleteAll();
    }

    @Test
    void enforcesAuthenticationAndAdminRoleOnWrites() throws Exception {
        String userJwt = token("guest@starlight.com", "USER", 2L);
        String adminJwt = token("admin@starlight.com", "ADMIN", 1L);

        mockMvc.perform(get("/api/properties"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/properties")
                        .header("Authorization", "Bearer " + userJwt))
                .andExpect(status().isOk());

        String body = """
                {"name":"Starlight Munnar","location":"Munnar","active":true}
                """;
        mockMvc.perform(post("/api/properties")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/properties")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        Property saved = repo.findAll().get(0);
        mockMvc.perform(get("/api/properties/" + saved.getId())
                        .header("X-Internal-Key", "test-internal-secret-key"))
                .andExpect(status().isOk());
    }

    private String token(String email, String role, Long userId) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        Date now = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("userId", userId)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 3600_000L))
                .signWith(key)
                .compact();
    }
}
