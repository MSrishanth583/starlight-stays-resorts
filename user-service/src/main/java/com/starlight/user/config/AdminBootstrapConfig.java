package com.starlight.user.config;

import com.starlight.user.entity.User;
import com.starlight.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminBootstrapConfig {

    @Bean
    public CommandLineRunner bootstrapAdmin(
            UserRepository repo,
            PasswordEncoder encoder,
            @Value("${app.admin.name:Starlight Admin}") String adminName,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword) {
        return args -> {
            if (adminEmail != null && !adminEmail.isBlank()
                    && adminPassword != null && adminPassword.length() >= 6
                    && !repo.existsByEmail(adminEmail.trim())) {
                repo.save(new User(
                        adminName,
                        adminEmail.trim(),
                        encoder.encode(adminPassword),
                        "ADMIN"
                ));
            }
        };
    }
}
