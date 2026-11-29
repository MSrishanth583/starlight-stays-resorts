package com.starlight.booking.security;

import com.starlight.booking.entity.Booking;
import com.starlight.booking.repository.BookingRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingRepository repo;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    void clean() {
        repo.deleteAll();
    }

    @Test
    void preventsUnauthorizedBookingAccessAndProtectsAdminEndpoints() throws Exception {
        Booking b = new Booking();
        b.setUserId(10L);
        b.setRoomId(1L);
        b.setCheckIn(LocalDate.now().plusDays(2));
        b.setCheckOut(LocalDate.now().plusDays(4));
        b.setStatus("CONFIRMED");
        b.setTotalAmount(5000.0);
        Booking saved = repo.save(b);

        String ownerJwt = token("owner@starlight.com", "USER", 10L);
        String otherJwt = token("other@starlight.com", "USER", 99L);
        String adminJwt = token("admin@starlight.com", "ADMIN", 1L);

        mockMvc.perform(get("/api/bookings/" + saved.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/bookings/" + saved.getId())
                        .header("Authorization", "Bearer " + otherJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/bookings/" + saved.getId())
                        .header("Authorization", "Bearer " + ownerJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/bookings/admin/all")
                        .header("Authorization", "Bearer " + ownerJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/bookings/admin/all")
                        .header("Authorization", "Bearer " + adminJwt))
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
