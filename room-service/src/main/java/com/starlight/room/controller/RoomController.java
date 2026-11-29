package com.starlight.room.controller;

import com.starlight.room.entity.Room;
import com.starlight.room.repository.RoomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomRepository repo;
    private final RestTemplate restTemplate;
    private final String propertyServiceUrl;

    @Autowired
    public RoomController(
            RoomRepository repo,
            RestTemplate restTemplate,
            @Value("${app.property-service.url:http://property-service}") String propertyServiceUrl) {
        this.repo = repo;
        this.restTemplate = restTemplate;
        this.propertyServiceUrl = propertyServiceUrl;
    }

    public RoomController(RoomRepository repo, RestTemplate restTemplate) {
        this(repo, restTemplate, "http://property-service");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Room create(@RequestBody Room room) {
        validateRoom(room);
        return repo.save(room);
    }

    @GetMapping
    public List<Room> all() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public Room get(@PathVariable Long id) {
        return repo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found")
        );
    }

    @PutMapping("/{id}")
    public Room update(@PathVariable Long id, @RequestBody Room r) {
        validateRoom(r);
        Room x = get(id);

        x.setRoomNumber(r.getRoomNumber());
        x.setRoomType(r.getRoomType());
        x.setPrice(r.getPrice());
        x.setCapacity(r.getCapacity());
        x.setStatus(r.getStatus());
        x.setDescription(r.getDescription());
        x.setPropertyId(r.getPropertyId());

        return repo.save(x);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        repo.delete(get(id));
    }

    @GetMapping("/search")
    public List<Room> search(
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Long propertyId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Integer capacity) {

        List<Long> propertyIds = new ArrayList<>();

        if (location != null && !location.isBlank()) {
            String url = propertyServiceUrl
                    + "/api/properties/search?location="
                    + URLEncoder.encode(location, StandardCharsets.UTF_8);

            try {
                ResponseEntity<List<PropertyResponse>> response = restTemplate.exchange(
                        url,
                        HttpMethod.GET,
                        null,
                        new ParameterizedTypeReference<List<PropertyResponse>>() {}
                );

                if (response.getBody() != null) {
                    for (PropertyResponse p : response.getBody()) {
                        propertyIds.add(p.getId());
                    }
                }
            } catch (Exception e) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Unable to contact Property Service"
                );
            }

            if (propertyIds.isEmpty()) {
                return List.of();
            }
        }

        Stream<Room> s = repo.findAll().stream();

        if (location != null && !location.isBlank()) {
            s = s.filter(r -> propertyIds.contains(r.getPropertyId()));
        }

        if (propertyId != null) {
            s = s.filter(r -> propertyId.equals(r.getPropertyId()));
        }

        if (type != null && !type.isBlank()) {
            s = s.filter(r -> type.equalsIgnoreCase(r.getRoomType()));
        }

        if (minPrice != null) {
            s = s.filter(r -> r.getPrice() >= minPrice);
        }

        if (maxPrice != null) {
            s = s.filter(r -> r.getPrice() <= maxPrice);
        }

        if (capacity != null) {
            s = s.filter(r -> r.getCapacity() >= capacity);
        }

        return s.filter(r -> "AVAILABLE".equalsIgnoreCase(r.getStatus())).toList();
    }

    @GetMapping("/availability")
    public List<Room> availability() {
        return repo.findByStatusIgnoreCase("AVAILABLE");
    }

    private void validateRoom(Room room) {
        if (room == null
                || room.getRoomNumber() == null || room.getRoomNumber().isBlank()
                || room.getRoomType() == null || room.getRoomType().isBlank()
                || room.getPrice() < 0
                || room.getCapacity() < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid room number, type, price and capacity are required"
            );
        }
    }

    public static class PropertyResponse {
        private Long id;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }
    }
}
