package com.starlight.property.controller;
import com.starlight.property.repository.PropertyRepository;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/properties/internal")
public class InternalStatsController {
 private final PropertyRepository repo;
 public InternalStatsController(PropertyRepository repo){this.repo=repo;}
 @GetMapping("/count") public Map<String,Long> count(){return Map.of("totalProperties",repo.count());}
}
