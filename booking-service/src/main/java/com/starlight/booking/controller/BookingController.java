package com.starlight.booking.controller;

import com.starlight.booking.client.PropertyClient;
import com.starlight.booking.client.PropertyStatsClient;
import com.starlight.booking.client.RoomClient;
import com.starlight.booking.client.RoomStatsClient;
import com.starlight.booking.client.UserClient;
import com.starlight.booking.client.UserStatsClient;
import com.starlight.booking.entity.Booking;
import com.starlight.booking.repository.BookingRepository;
import com.starlight.booking.security.JwtUtil;
import com.starlight.booking.service.RoomIntegrationService;
import feign.FeignException;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/api/bookings")
@SecurityRequirement(name = "bearerAuth")
public class BookingController {

    private final BookingRepository repo;
    private final RoomIntegrationService roomIntegrationService;
    private final PropertyClient properties;
    private final UserClient userClient;
    private final JwtUtil jwt;

    private final UserStatsClient userStats;
    private final RoomStatsClient roomStats;
    private final PropertyStatsClient propertyStats;

    public BookingController(
            BookingRepository repo,
            RoomIntegrationService roomIntegrationService,
            PropertyClient properties,
            UserClient userClient,
            JwtUtil jwt,
            UserStatsClient userStats,
            RoomStatsClient roomStats,
            PropertyStatsClient propertyStats) {
        this.repo = repo;
        this.roomIntegrationService = roomIntegrationService;
        this.properties = properties;
        this.userClient = userClient;
        this.jwt = jwt;
        this.userStats = userStats;
        this.roomStats = roomStats;
        this.propertyStats = propertyStats;
    }

    public record BookingRequest(
            Long roomId,
            LocalDate checkIn,
            LocalDate checkOut
    ) {}

    private String token(String auth) {
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing JWT");
        }
        return auth.substring(7);
    }

    private Long currentUser(String auth) {
        try {
            Long uid = jwt.userId(token(auth));
            if (uid == null || uid <= 0) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid user claim in JWT");
            }
            return uid;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid JWT");
        }
    }

    private String currentRole(String auth) {
        try {
            return jwt.role(token(auth));
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid JWT");
        }
    }

    private void requireAdmin(String auth) {
        if (!"ADMIN".equals(currentRole(auth))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ADMIN role required");
        }
    }

    // 1. CREATE BOOKING
    @PostMapping
    public ResponseEntity<?> book(
            @Parameter(hidden = true)
            @RequestHeader("Authorization") String auth,
            @RequestBody BookingRequest req) {

        if (req == null
                || req.roomId() == null
                || req.checkIn() == null
                || req.checkOut() == null
                || !req.checkIn().isBefore(req.checkOut())) {
            return ResponseEntity.badRequest().body("Provide valid roomId, checkIn and checkOut");
        }

        if (req.checkIn().isBefore(LocalDate.now())) {
            return ResponseEntity.badRequest().body("Check-in cannot be in the past");
        }

        Long uid = currentUser(auth);

        // Validate user reference through User Service
        try {
            UserClient.UserEmailDTO user = userClient.getUserEmailDetails(uid);
            if (user == null || user.id() == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
            }
        } catch (FeignException.NotFound ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("User Service is temporarily unavailable. Please try again later.");
        }

        // Get room details through Room Service
        RoomClient.RoomDTO room = roomIntegrationService.getRoom(req.roomId());

        if (room == null) {
            return ResponseEntity.notFound().build();
        }

        if ("SERVICE_UNAVAILABLE".equalsIgnoreCase(room.status())) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Room Service is temporarily unavailable. Please try again later.");
        }

        if (!"AVAILABLE".equalsIgnoreCase(room.status())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Room is not available");
        }

        // Check booking date conflicts
        long conflicts = repo.countOverlaps(req.roomId(), req.checkIn(), req.checkOut());
        if (conflicts > 0) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Room is not available for selected dates");
        }

        long nights = ChronoUnit.DAYS.between(req.checkIn(), req.checkOut());

        Booking booking = new Booking();
        booking.setUserId(uid);
        booking.setRoomId(req.roomId());
        booking.setCheckIn(req.checkIn());
        booking.setCheckOut(req.checkOut());
        booking.setStatus("CONFIRMED");
        booking.setTotalAmount(nights * room.price());

        Booking savedBooking = repo.save(booking);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedBooking);
    }

    // 2. SEARCH AVAILABLE ROOMS BY DATE
    @GetMapping("/availability")
    public List<RoomClient.RoomDTO> searchAvailableRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {

        if (checkIn == null
                || checkOut == null
                || !checkIn.isBefore(checkOut)
                || checkIn.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide valid future dates");
        }

        List<RoomClient.RoomDTO> allRooms = roomIntegrationService.getAllRooms();
        if (allRooms == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Room Service is temporarily unavailable"
            );
        }

        return allRooms.stream()
                .filter(r -> "AVAILABLE".equalsIgnoreCase(r.status()))
                .filter(r -> repo.countOverlaps(r.id(), checkIn, checkOut) == 0)
                .toList();
    }

    // 3. VIEW MY BOOKINGS
    @GetMapping("/my")
    public List<Booking> my(
            @Parameter(hidden = true)
            @RequestHeader("Authorization") String auth) {
        return repo.findByUserId(currentUser(auth));
    }

    // 4. GET BOOKING BY ID (owner or ADMIN only)
    @GetMapping("/{id}")
    public ResponseEntity<?> get(
            @Parameter(hidden = true)
            @RequestHeader("Authorization") String auth,
            @PathVariable Long id) {
        Long uid = currentUser(auth);
        String role = currentRole(auth);

        Booking booking = repo.findById(id).orElse(null);
        if (booking == null) {
            return ResponseEntity.notFound().build();
        }
        if (!"ADMIN".equals(role) && !booking.getUserId().equals(uid)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Not your booking");
        }
        return ResponseEntity.ok(booking);
    }

    // 5. CANCEL BOOKING
    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(
            @Parameter(hidden = true)
            @RequestHeader("Authorization") String auth,
            @PathVariable Long id) {

        Long uid = currentUser(auth);
        Booking booking = repo.findById(id).orElse(null);

        if (booking == null) {
            return ResponseEntity.notFound().build();
        }

        if (!booking.getUserId().equals(uid)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Not your booking");
        }

        if ("CANCELLED".equalsIgnoreCase(booking.getStatus())) {
            return ResponseEntity.badRequest().body("Booking is already cancelled");
        }

        booking.setStatus("CANCELLED");
        Booking savedBooking = repo.save(booking);
        return ResponseEntity.ok(savedBooking);
    }

    // 6. ADMIN - VIEW ALL BOOKINGS
    @GetMapping("/admin/all")
    public List<Booking> allForAdmin(
            @Parameter(hidden = true)
            @RequestHeader("Authorization") String auth) {
        requireAdmin(auth);
        return repo.findAll();
    }

    // 7. ADMIN - VIEW BOOKINGS BY LOCATION AND DATE
    @GetMapping("/admin/by-location-date")
    public List<Map<String, Object>> bookingsByLocationAndDate(
            @Parameter(hidden = true)
            @RequestHeader("Authorization") String auth,
            @RequestParam String location,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        requireAdmin(auth);

        if (location == null || location.isBlank() || date == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Location and date are required");
        }

        String searchLocation = location.trim();
        List<Booking> matchingBookings = repo.findConfirmedBookingsOnDate(date);
        List<Map<String, Object>> results = new ArrayList<>();

        for (Booking booking : matchingBookings) {
            try {
                RoomClient.RoomDTO room = roomIntegrationService.getRoom(booking.getRoomId());
                if (room == null
                        || "SERVICE_UNAVAILABLE".equalsIgnoreCase(room.status())
                        || room.propertyId() == null) {
                    continue;
                }

                PropertyClient.PropertyDTO property = properties.getProperty(room.propertyId());
                if (property == null || !property.active()) {
                    continue;
                }

                if (property.location() == null
                        || !property.location().toLowerCase(Locale.ROOT)
                                .contains(searchLocation.toLowerCase(Locale.ROOT))) {
                    continue;
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("bookingId", booking.getId());
                result.put("userId", booking.getUserId());
                result.put("bookingDate", date);
                result.put("checkIn", booking.getCheckIn());
                result.put("checkOut", booking.getCheckOut());
                result.put("bookingStatus", booking.getStatus());
                result.put("totalAmount", booking.getTotalAmount());

                result.put("roomId", room.id());
                result.put("roomNumber", room.roomNumber());
                result.put("roomType", room.roomType());
                result.put("roomPrice", room.price());
                result.put("roomStatus", room.status());

                result.put("propertyId", property.id());
                result.put("propertyName", property.name());
                result.put("location", property.location());
                result.put("address", property.address());

                results.add(result);
            } catch (Exception ex) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Unable to retrieve room or property information"
                );
            }
        }

        return results;
    }

    // 8. ADMIN DASHBOARD
    @GetMapping("/admin/dashboard")
    public Map<String, Object> dashboard(
            @Parameter(hidden = true)
            @RequestHeader("Authorization") String auth) {

        requireAdmin(auth);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalBookings", repo.count());
        data.put("confirmedBookings", repo.countByStatus("CONFIRMED"));
        data.put("cancelledBookings", repo.countByStatus("CANCELLED"));

        try {
            data.putAll(userStats.countUsers());
        } catch (Exception e) {
            data.put("totalUsers", "UNAVAILABLE");
        }

        try {
            data.putAll(roomStats.countRooms());
        } catch (Exception e) {
            data.put("totalRooms", "UNAVAILABLE");
        }

        try {
            data.putAll(propertyStats.countProperties());
        } catch (Exception e) {
            data.put("totalProperties", "UNAVAILABLE");
        }

        return data;
    }
}
