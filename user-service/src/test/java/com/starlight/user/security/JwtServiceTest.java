package com.starlight.user.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = "TestOnlyJwtSecretKeyForAutomatedUnitTestsMustBeAtLeast32BytesLong";

    @Test
    void generatesAndParsesValidJwtWithClaims() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600_000L);
        String token = jwtService.generate("alice@starlight.com", "USER", 42L);

        assertThat(token).isNotBlank();
        Claims claims = jwtService.parseClaims(token);
        assertThat(claims.getSubject()).isEqualTo("alice@starlight.com");
        assertThat(claims.get("role", String.class)).isEqualTo("USER");
        assertThat(claims.get("userId", Number.class).longValue()).isEqualTo(42L);
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void rejectsTamperedTokenAndShortSecret() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600_000L);
        String token = jwtService.generate("alice@starlight.com", "USER", 42L);

        assertThatThrownBy(() -> jwtService.parseClaims(token + "tampered"))
                .isInstanceOf(JwtException.class);

        assertThatThrownBy(() -> new JwtService("too-short", 3600_000L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
