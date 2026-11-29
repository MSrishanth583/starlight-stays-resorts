
package com.starlight.user.controller;

import com.starlight.user.entity.User;
import com.starlight.user.repository.UserRepository;
import com.starlight.user.security.JwtService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(
            UserRepository repo,
            PasswordEncoder encoder,
            JwtService jwt) {

        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    // Registration request
    public record RegisterRequest(
            @NotBlank String name,
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6) String password) {
    }

    // Login request
    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password) {
    }

    // 1. USER REGISTRATION - NO EMAIL

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest r) {

        // Check whether email is already registered
        if (repo.existsByEmail(r.email())) {
            return ResponseEntity.status(409)
                    .body("Email already registered");
        }

        // Create new user
        User u = new User(
                r.name(),
                r.email(),
                encoder.encode(r.password()),
                "USER"
        );

        // Save user in database
        repo.save(u);

        return ResponseEntity.status(201)
                .body("User registered successfully");
    }

    // 2. USER LOGIN - JWT TOKEN GENERATION

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest r) {

        User u = repo.findByEmail(r.email()).orElse(null);

        if (u == null ||
                !encoder.matches(r.password(), u.getPassword())) {

            return ResponseEntity.status(401)
                    .body("Invalid email or password");
        }

        return ResponseEntity.ok(
                java.util.Map.of(
                        "token", jwt.generate(
                                u.getEmail(),
                                u.getRole(),
                                u.getId()
                        ),
                        "userId", u.getId()
                )
        );
    }
}
