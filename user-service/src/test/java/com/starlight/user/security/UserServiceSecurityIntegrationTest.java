package com.starlight.user.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlight.user.entity.User;
import com.starlight.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserServiceSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void cleanDb() {
        userRepository.deleteAll();
    }

    @Test
    void registerAndLoginWorkEndToEndAndPasswordIsNeverSerialized() throws Exception {
        String registerJson = """
                {"name":"Alice","email":"alice@starlight.com","password":"password123"}
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated());

        // Verify password hash is never exposed when User entity is serialized
        User saved = userRepository.findByEmail("alice@starlight.com").orElseThrow();
        String serializedUser = objectMapper.writeValueAsString(saved);
        assertThat(serializedUser).doesNotContain("password");
        assertThat(serializedUser).doesNotContain("$2a$");

        String loginJson = """
                {"email":"alice@starlight.com","password":"password123"}
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.userId").value(saved.getId()));
    }

    @Test
    void internalEndpointsRequireAdminOrInternalSecret() throws Exception {
        User u = userRepository.save(new User("Bob", "bob@starlight.com", passwordEncoder.encode("secret123"), "USER"));
        String userJwt = jwtService.generate(u.getEmail(), "USER", u.getId());
        String adminJwt = jwtService.generate("admin@starlight.com", "ADMIN", 999L);

        mockMvc.perform(get("/api/auth/internal/count"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/internal/count")
                        .header("Authorization", "Bearer " + userJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/auth/internal/count")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(1));

        mockMvc.perform(get("/api/users/" + u.getId() + "/email-details")
                        .header("X-Internal-Key", "test-internal-secret-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bob@starlight.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
}
