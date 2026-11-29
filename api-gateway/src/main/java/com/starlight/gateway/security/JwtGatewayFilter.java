package com.starlight.gateway.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.*;
import org.springframework.core.Ordered;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Set;
@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {
 private final SecretKey key;
 public JwtGatewayFilter(@Value("${jwt.secret}") String secret){
  key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
 }
 public Mono<Void> filter(ServerWebExchange ex, GatewayFilterChain chain){
  String path=ex.getRequest().getURI().getPath();
  if(path.equals("/api/auth/register") || path.equals("/api/auth/login")
      || path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs")
      || path.equals("/actuator/health") || path.startsWith("/actuator/health/")) return chain.filter(ex);
  String header=ex.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
  try {
   if(header==null || !header.startsWith("Bearer ")) return reject(ex,HttpStatus.UNAUTHORIZED);
   Claims claims=Jwts.parser().verifyWith(key).build().parseSignedClaims(header.substring(7)).getPayload();
   String role=String.valueOf(claims.get("role"));
   HttpMethod method=ex.getRequest().getMethod();
   boolean write=HttpMethod.POST.equals(method)||HttpMethod.PUT.equals(method)||HttpMethod.PATCH.equals(method)||HttpMethod.DELETE.equals(method);
   if(path.startsWith("/api/properties") && write && !"ADMIN".equals(role)) return reject(ex,HttpStatus.FORBIDDEN);
   if(path.startsWith("/api/rooms") && write && !Set.of("ADMIN","PROPERTY_MANAGER").contains(role)) return reject(ex,HttpStatus.FORBIDDEN);
   if((path.contains("/admin/") || path.contains("/internal/")) && !"ADMIN".equals(role)) return reject(ex,HttpStatus.FORBIDDEN);
   return chain.filter(ex);
  } catch(Exception e){return reject(ex,HttpStatus.UNAUTHORIZED);}
 }
 private Mono<Void> reject(ServerWebExchange ex,HttpStatus status){ex.getResponse().setStatusCode(status);return ex.getResponse().setComplete();}
 public int getOrder(){return -1;}
}
