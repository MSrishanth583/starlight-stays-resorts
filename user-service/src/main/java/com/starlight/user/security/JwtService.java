package com.starlight.user.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {
 private final SecretKey key; private final long expiration;
 public JwtService(@Value("${jwt.secret}") String secret,@Value("${jwt.expiration}") long expiration){
  key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.expiration=expiration;
 }
 public String generate(String email,String role,Long userId){
  Date now=new Date();
  return Jwts.builder().subject(email).claim("role",role).claim("userId",userId)
    .issuedAt(now).expiration(new Date(now.getTime()+expiration)).signWith(key).compact();
 }
}
