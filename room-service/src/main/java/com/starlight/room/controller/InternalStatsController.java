package com.starlight.room.controller;
import com.starlight.room.repository.RoomRepository;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/rooms/internal")
public class InternalStatsController {
 private final RoomRepository repo;
 public InternalStatsController(RoomRepository repo){this.repo=repo;}
 @GetMapping("/count") public Map<String,Long> count(){return Map.of("totalRooms",repo.count());}
}
