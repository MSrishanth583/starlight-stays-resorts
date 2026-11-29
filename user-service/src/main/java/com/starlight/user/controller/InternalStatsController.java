package com.starlight.user.controller;
import com.starlight.user.repository.UserRepository;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/auth/internal")
public class InternalStatsController {
 private final UserRepository repo;
 public InternalStatsController(UserRepository repo){this.repo=repo;}
 @GetMapping("/count") public Map<String,Long> count(){return Map.of("totalUsers",repo.count());}
}
