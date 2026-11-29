package com.starlight.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {

    private final SecretKey key;

    public JwtGatewayFilter(@Value("${jwt.secret}") String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes long");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange ex, GatewayFilterChain chain) {
        if (HttpMethod.OPTIONS.equals(ex.getRequest().getMethod())) {
            return chain.filter(ex);
        }

        String path = ex.getRequest().getURI().getPath();
        if (isPublicPath(path)) {
            return chain.filter(ex);
        }

        String header = ex.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        try {
            if (header == null || !header.startsWith("Bearer ")) {
                return reject(ex, HttpStatus.UNAUTHORIZED);
            }
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(header.substring(7))
                    .getPayload();

            String role = String.valueOf(claims.get("role"));
            HttpMethod method = ex.getRequest().getMethod();
            boolean write = HttpMethod.POST.equals(method)
                    || HttpMethod.PUT.equals(method)
                    || HttpMethod.PATCH.equals(method)
                    || HttpMethod.DELETE.equals(method);

            if (path.startsWith("/api/properties") && write && !"ADMIN".equals(role)) {
                return reject(ex, HttpStatus.FORBIDDEN);
            }
            if (path.startsWith("/api/rooms") && write && !Set.of("ADMIN", "PROPERTY_MANAGER").contains(role)) {
                return reject(ex, HttpStatus.FORBIDDEN);
            }
            if ((path.contains("/admin/") || path.contains("/internal/")) && !"ADMIN".equals(role)) {
                return reject(ex, HttpStatus.FORBIDDEN);
            }
            return chain.filter(ex);
        } catch (Exception e) {
            return reject(ex, HttpStatus.UNAUTHORIZED);
        }
    }

    private boolean isPublicPath(String path) {
        return path.equals("/api/auth/register")
                || path.equals("/api/auth/login")
                || path.equals("/swagger-ui.html")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/webjars/")
                || path.startsWith("/v3/api-docs")
                || path.equals("/actuator/health")
                || path.startsWith("/actuator/health/");
    }

    private Mono<Void> reject(ServerWebExchange ex, HttpStatus status) {
        ex.getResponse().setStatusCode(status);
        return ex.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
