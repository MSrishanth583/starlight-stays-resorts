package com.starlight.user.controller;

import com.starlight.user.entity.User;
import com.starlight.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserInternalController {

    private final UserRepository repo;

    public UserInternalController(UserRepository repo) {
        this.repo = repo;
    }

    public record UserEmailDTO(Long id, String name, String email) {}

    @GetMapping("/{id}/email-details")
    public UserEmailDTO getUserEmailDetails(@PathVariable Long id) {
        User user = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return new UserEmailDTO(user.getId(), user.getName(), user.getEmail());
    }
}
