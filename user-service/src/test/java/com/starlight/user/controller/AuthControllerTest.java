package com.starlight.user.controller;

import com.starlight.user.entity.User;
import com.starlight.user.repository.UserRepository;
import com.starlight.user.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRepository repo;

    private PasswordEncoder encoder;
    private JwtService jwtService;
    private AuthController controller;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("TestOnlyJwtSecretKeyForAutomatedUnitTestsMustBeAtLeast32BytesLong", 3600_000L);
        controller = new AuthController(repo, encoder, jwtService);
    }

    @Test
    void registerSuccessHashesPasswordWithBCrypt() {
        when(repo.existsByEmail("john@starlight.com")).thenReturn(false);
        when(repo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseEntity<?> response = controller.register(
                new AuthController.RegisterRequest("John Doe", "john@starlight.com", "secret123")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo("User registered successfully");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repo).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("john@starlight.com");
        assertThat(saved.getRole()).isEqualTo("USER");
        assertThat(saved.getPassword()).isNotEqualTo("secret123");
        assertThat(encoder.matches("secret123", saved.getPassword())).isTrue();
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(repo.existsByEmail("dup@starlight.com")).thenReturn(true);

        ResponseEntity<?> response = controller.register(
                new AuthController.RegisterRequest("Dup", "dup@starlight.com", "secret123")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isEqualTo("Email already registered");
        verify(repo, never()).save(any());
    }

    @Test
    void loginSuccessReturnsJwtAndUserId() {
        User user = new User("John", "john@starlight.com", encoder.encode("secret123"), "USER");
        user.setId(7L);
        when(repo.findByEmail("john@starlight.com")).thenReturn(Optional.of(user));

        ResponseEntity<?> response = controller.login(
                new AuthController.LoginRequest("john@starlight.com", "secret123")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("userId")).isEqualTo(7L);
        String token = (String) body.get("token");
        assertThat(jwtService.parseClaims(token).getSubject()).isEqualTo("john@starlight.com");
        assertThat(jwtService.parseClaims(token).get("role")).isEqualTo("USER");
    }

    @Test
    void loginRejectsWrongPasswordOrUnknownEmail() {
        User user = new User("John", "john@starlight.com", encoder.encode("secret123"), "USER");
        when(repo.findByEmail("john@starlight.com")).thenReturn(Optional.of(user));
        when(repo.findByEmail("missing@starlight.com")).thenReturn(Optional.empty());

        ResponseEntity<?> wrongPass = controller.login(
                new AuthController.LoginRequest("john@starlight.com", "wrongpass")
        );
        ResponseEntity<?> missingUser = controller.login(
                new AuthController.LoginRequest("missing@starlight.com", "secret123")
        );

        assertThat(wrongPass.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(missingUser.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
