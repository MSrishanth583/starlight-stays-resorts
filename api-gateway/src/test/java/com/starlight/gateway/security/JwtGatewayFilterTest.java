package com.starlight.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtGatewayFilterTest {

    private static final String TEST_SECRET = "TestOnlyJwtSecretKeyForAutomatedUnitTestsMustBeAtLeast32BytesLong";

    private JwtGatewayFilter filter;
    private SecretKey key;

    @BeforeEach
    void setUp() {
        filter = new JwtGatewayFilter(TEST_SECRET);
        key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void constructorRejectsShortSecret() {
        assertThatThrownBy(() -> new JwtGatewayFilter("short-secret"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void allowsPublicAuthAndSwaggerAndHealthEndpointsWithoutToken() {
        String[] publicPaths = {
                "/api/auth/register",
                "/api/auth/login",
                "/swagger-ui.html",
                "/swagger-ui/index.html",
                "/webjars/swagger-ui/index.css",
                "/v3/api-docs/user-service",
                "/actuator/health"
        };

        for (String path : publicPaths) {
            AtomicBoolean called = new AtomicBoolean(false);
            GatewayFilterChain chain = exchange -> {
                called.set(true);
                return Mono.empty();
            };
            MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(path).build());
            filter.filter(exchange, chain).block();
            assertThat(called).as("Path %s should bypass auth", path).isTrue();
        }
    }

    @Test
    void rejectsMissingOrInvalidJwtWithUnauthorized() {
        MockServerWebExchange noHeader = MockServerWebExchange.from(MockServerHttpRequest.get("/api/bookings/my").build());
        filter.filter(noHeader, ex -> Mono.empty()).block();
        assertThat(noHeader.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        MockServerWebExchange badToken = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/bookings/my")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token")
                        .build()
        );
        filter.filter(badToken, ex -> Mono.empty()).block();
        assertThat(badToken.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void enforcesRoleBasedAuthorizationOnProtectedRoutes() {
        String userToken = generateToken("guest@starlight.com", "USER", 10L);
        String managerToken = generateToken("mgr@starlight.com", "PROPERTY_MANAGER", 20L);
        String adminToken = generateToken("admin@starlight.com", "ADMIN", 1L);

        // USER cannot POST property
        MockServerWebExchange userPostProp = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/properties")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .build()
        );
        filter.filter(userPostProp, ex -> Mono.empty()).block();
        assertThat(userPostProp.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // USER cannot access admin bookings
        MockServerWebExchange userAdmin = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/bookings/admin/all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .build()
        );
        filter.filter(userAdmin, ex -> Mono.empty()).block();
        assertThat(userAdmin.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // USER can GET properties
        AtomicBoolean userGetAllowed = new AtomicBoolean(false);
        MockServerWebExchange userGetProp = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/properties")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .build()
        );
        filter.filter(userGetProp, ex -> {
            userGetAllowed.set(true);
            return Mono.empty();
        }).block();
        assertThat(userGetAllowed).isTrue();

        // PROPERTY_MANAGER can POST room but cannot POST property
        AtomicBoolean mgrRoomAllowed = new AtomicBoolean(false);
        MockServerWebExchange mgrPostRoom = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .build()
        );
        filter.filter(mgrPostRoom, ex -> {
            mgrRoomAllowed.set(true);
            return Mono.empty();
        }).block();
        assertThat(mgrRoomAllowed).isTrue();

        MockServerWebExchange mgrPostProp = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/properties")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .build()
        );
        filter.filter(mgrPostProp, ex -> Mono.empty()).block();
        assertThat(mgrPostProp.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // ADMIN can POST property and access admin routes
        AtomicBoolean adminAllowed = new AtomicBoolean(false);
        MockServerWebExchange adminPostProp = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/properties")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .build()
        );
        filter.filter(adminPostProp, ex -> {
            adminAllowed.set(true);
            return Mono.empty();
        }).block();
        assertThat(adminAllowed).isTrue();
    }

    private String generateToken(String email, String role, Long userId) {
        Date now = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("userId", userId)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 3600_000))
                .signWith(key)
                .compact();
    }
}
