package com.starlight.user.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlight.user.entity.User;
import com.starlight.user.repository.UserRepository;
import com.starlight.user.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class AuthControllerTest {
    private final Map<String, User> users = new HashMap<>();
    private final AtomicLong ids = new AtomicLong();
    private AuthController controller;

    @BeforeEach
    void setUp() {
        users.clear(); ids.set(0);
        UserRepository repository = fake(UserRepository.class, (method, args) -> switch (method) {
            case "existsByEmail" -> users.containsKey(args[0]);
            case "findByEmail" -> Optional.ofNullable(users.get(args[0]));
            case "save" -> { User user = (User) args[0]; if (user.getId() == null) user.setId(ids.incrementAndGet()); users.put(user.getEmail(), user); yield user; }
            default -> throw new UnsupportedOperationException(method);
        });
        controller = new AuthController(repository, new BCryptPasswordEncoder(4),
                new JwtService("test-key-that-is-long-enough-for-hs256", 60_000));
    }

    @Test
    void registrationHashesPasswordAndCreatesRegularUser() {
        ResponseEntity<?> response = controller.register(
                new AuthController.RegisterRequest("Guest", "guest@example.com", "safe-pass"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        User saved = users.get("guest@example.com");
        assertEquals("USER", saved.getRole());
        assertNotEquals("safe-pass", saved.getPassword());
        assertTrue(new BCryptPasswordEncoder().matches("safe-pass", saved.getPassword()));
        assertFalse(response.getBody().toString().contains(saved.getPassword()));
    }

    @Test
    void registrationRejectsDuplicateEmail() {
        controller.register(new AuthController.RegisterRequest("Guest", "guest@example.com", "safe-pass"));

        ResponseEntity<?> response = controller.register(
                new AuthController.RegisterRequest("Again", "guest@example.com", "other-pass"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Guest", users.get("guest@example.com").getName());
    }

    @Test
    void loginReturnsJwtAndNeverReturnsPasswordHash() throws Exception {
        controller.register(new AuthController.RegisterRequest("Guest", "guest@example.com", "safe-pass"));

        ResponseEntity<?> response = controller.login(
                new AuthController.LoginRequest("guest@example.com", "safe-pass"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(((Map<?, ?>) response.getBody()).containsKey("token"));
        String json = new ObjectMapper().writeValueAsString(users.get("guest@example.com"));
        assertFalse(json.contains("password"));
        assertFalse(json.contains(users.get("guest@example.com").getPassword()));
    }

    @Test
    void loginRejectsInvalidCredentials() {
        ResponseEntity<?> response = controller.login(
                new AuthController.LoginRequest("guest@example.com", "wrong-pass"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @FunctionalInterface
    private interface Invocation { Object call(String method, Object[] args); }

    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> invocation.call(method.getName(), args == null ? new Object[0] : args));
    }
}
