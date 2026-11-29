package com.starlight.booking.controller;

import com.starlight.booking.client.*;
import com.starlight.booking.entity.Booking;
import com.starlight.booking.repository.BookingRepository;
import com.starlight.booking.security.JwtUtil;
import com.starlight.booking.service.RoomIntegrationService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class BookingControllerTest {
    private static final String SECRET = "test-key-that-is-long-enough-for-hs256";
    private final Map<Long, Booking> bookings = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();
    private final long[] overlaps = {0};
    private final RoomClient.RoomDTO[] room = {room("AVAILABLE", 125.0)};
    private BookingController controller;

    @BeforeEach void setUp() {
        bookings.clear(); ids.set(0); overlaps[0] = 0; room[0] = room("AVAILABLE", 125.0);
        BookingRepository repository = (BookingRepository) Proxy.newProxyInstance(BookingRepository.class.getClassLoader(),
                new Class<?>[]{BookingRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "countOverlaps" -> overlaps[0];
                    case "save" -> { Booking b = (Booking) args[0]; if (b.getId() == null) b.setId(ids.incrementAndGet()); bookings.put(b.getId(), b); yield b; }
                    case "findById" -> Optional.ofNullable(bookings.get(args[0]));
                    case "findByUserId" -> bookings.values().stream().filter(b -> b.getUserId().equals(args[0])).toList();
                    case "findAll" -> new ArrayList<>(bookings.values());
                    case "count" -> (long) bookings.size();
                    case "countByStatus" -> bookings.values().stream().filter(b -> b.getStatus().equals(args[0])).count();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        RoomClient roomClient = fake(RoomClient.class, (method, args) -> switch (method) {
            case "getRoom" -> room[0];
            case "getAllRooms" -> List.of(room[0]);
            default -> throw new UnsupportedOperationException(method);
        });
        RoomIntegrationService roomIntegration = new RoomIntegrationService(roomClient);
        PropertyClient propertyClient = fake(PropertyClient.class, (method, args) -> null);
        UserStatsClient userStats = fake(UserStatsClient.class, (method, args) -> Map.of("totalUsers", 0L));
        RoomStatsClient roomStats = fake(RoomStatsClient.class, (method, args) -> Map.of("totalRooms", 0L));
        PropertyStatsClient propertyStats = fake(PropertyStatsClient.class, (method, args) -> Map.of("totalProperties", 0L));
        controller = new BookingController(repository, roomIntegration, propertyClient,
                new JwtUtil(SECRET), userStats, roomStats, propertyStats);
    }

    @Test void createsBookingForAvailableRoomAndComputesAmount() {
        LocalDate start = LocalDate.now().plusDays(3);
        ResponseEntity<?> response = controller.book(auth(41L, "USER"),
                new BookingController.BookingRequest(12L, start, start.plusDays(2)));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        Booking booking = (Booking) response.getBody();
        assertEquals(41L, booking.getUserId());
        assertEquals(12L, booking.getRoomId());
        assertEquals("CONFIRMED", booking.getStatus());
        assertEquals(250.0, booking.getTotalAmount());
    }

    @Test void rejectsInvalidDateRangeAndOverlappingBooking() {
        LocalDate start = LocalDate.now().plusDays(3);
        ResponseEntity<?> invalid = controller.book(auth(41L, "USER"),
                new BookingController.BookingRequest(12L, start, start));
        assertEquals(HttpStatus.BAD_REQUEST, invalid.getStatusCode());

        overlaps[0] = 1;
        ResponseEntity<?> overlap = controller.book(auth(41L, "USER"),
                new BookingController.BookingRequest(12L, start, start.plusDays(1)));
        assertEquals(HttpStatus.CONFLICT, overlap.getStatusCode());
        assertTrue(bookings.isEmpty());
    }

    @Test void rejectsUnavailableRoom() {
        room[0] = room("MAINTENANCE", 125.0);
        LocalDate start = LocalDate.now().plusDays(3);
        ResponseEntity<?> response = controller.book(auth(41L, "USER"),
                new BookingController.BookingRequest(12L, start, start.plusDays(1)));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertTrue(bookings.isEmpty());
    }

    @Test void onlyOwnerOrAdminCanReadBookingById() {
        Booking booking = booking(99L);
        bookings.put(8L, booking);
        booking.setId(8L);

        assertEquals(HttpStatus.FORBIDDEN, controller.get(auth(41L, "USER"), 8L).getStatusCode());
        assertEquals(HttpStatus.OK, controller.get(auth(99L, "USER"), 8L).getStatusCode());
        assertEquals(HttpStatus.OK, controller.get(auth(41L, "ADMIN"), 8L).getStatusCode());
    }

    @Test void cancellationRequiresOwnerAndPersistsStatus() {
        Booking booking = booking(41L);
        booking.setId(8L);
        bookings.put(8L, booking);

        ResponseEntity<?> response = controller.cancel(auth(41L, "USER"), 8L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("CANCELLED", booking.getStatus());
    }

    private String auth(Long userId, String role) {
        Date now = new Date();
        String token = Jwts.builder().subject("guest@example.com").claim("userId", userId).claim("role", role)
                .issuedAt(now).expiration(new Date(now.getTime() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).compact();
        return "Bearer " + token;
    }

    private RoomClient.RoomDTO room(String status, double price) {
        return new RoomClient.RoomDTO(12L, "A-12", "DELUXE", price, 2, status, "", 7L);
    }

    private Booking booking(Long userId) {
        Booking booking = new Booking(); booking.setUserId(userId); booking.setRoomId(12L); booking.setStatus("CONFIRMED");
        booking.setCheckIn(LocalDate.now().plusDays(3)); booking.setCheckOut(LocalDate.now().plusDays(4));
        return booking;
    }

    @FunctionalInterface private interface Invocation { Object call(String method, Object[] args); }
    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> invocation.call(method.getName(), args == null ? new Object[0] : args));
    }
}
