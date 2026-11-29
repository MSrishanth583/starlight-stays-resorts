package com.starlight.booking.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
@Component
public class JwtUtil {
 private final SecretKey key;
 public JwtUtil(@Value("${jwt.secret}") String secret){key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));}
 public Long userId(String token){return ((Number)Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().get("userId")).longValue();}
 public String role(String token){return String.valueOf(Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().get("role"));}
}
