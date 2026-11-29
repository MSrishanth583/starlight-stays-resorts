package com.starlight.gateway.config;
import org.springframework.context.annotation.*;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
@Configuration
public class SecurityConfig {
 @Bean SecurityWebFilterChain security(ServerHttpSecurity http){
  return http.csrf(ServerHttpSecurity.CsrfSpec::disable).authorizeExchange(a->a.anyExchange().permitAll()).build();
 }
}
