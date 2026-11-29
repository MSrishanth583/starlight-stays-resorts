package com.starlight.room.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RoomSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Test
    void enforcesRoleAuthorizationOnRoomEndpoints() throws Exception {
        String userJwt = token("guest@starlight.com", "USER", 2L);
        String managerJwt = token("mgr@starlight.com", "PROPERTY_MANAGER", 3L);

        mockMvc.perform(get("/api/rooms"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/rooms")
                        .header("Authorization", "Bearer " + userJwt))
                .andExpect(status().isOk());

        String roomJson = """
                {"roomNumber":"505","roomType":"SUITE","price":7500,"capacity":3,"status":"AVAILABLE","propertyId":1}
                """;
        mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roomJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + managerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roomJson))
                .andExpect(status().isCreated());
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
