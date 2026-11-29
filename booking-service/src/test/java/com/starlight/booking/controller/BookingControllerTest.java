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
import feign.Request;
import feign.RequestTemplate;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingControllerTest {

    private static final String TEST_SECRET = "TestOnlyJwtSecretKeyForAutomatedUnitTestsMustBeAtLeast32BytesLong";

    @Mock
    private BookingRepository repo;
    @Mock
    private RoomIntegrationService roomIntegrationService;
    @Mock
    private PropertyClient propertyClient;
    @Mock
    private UserClient userClient;
    @Mock
    private UserStatsClient userStatsClient;
    @Mock
    private RoomStatsClient roomStatsClient;
    @Mock
    private PropertyStatsClient propertyStatsClient;

    private JwtUtil jwtUtil;
    private BookingController controller;
    private String userAuth;
    private String otherUserAuth;
    private String adminAuth;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(TEST_SECRET);
        controller = new BookingController(
                repo,
                roomIntegrationService,
                propertyClient,
                userClient,
                jwtUtil,
                userStatsClient,
                roomStatsClient,
                propertyStatsClient
        );
        userAuth = "Bearer " + token("user1@starlight.com", "USER", 10L);
        otherUserAuth = "Bearer " + token("user2@starlight.com", "USER", 20L);
        adminAuth = "Bearer " + token("admin@starlight.com", "ADMIN", 1L);
    }

    @Test
    void createBookingValidatesUserAndRoomAndSavesConfirmedBooking() {
        LocalDate in = LocalDate.now().plusDays(5);
        LocalDate out = LocalDate.now().plusDays(8);

        when(userClient.getUserEmailDetails(10L)).thenReturn(new UserClient.UserEmailDTO(10L, "Guest", "user1@starlight.com"));
        when(roomIntegrationService.getRoom(100L)).thenReturn(
                new RoomClient.RoomDTO(100L, "101", "DELUXE", 2500.0, 2, "AVAILABLE", "Sea View", 1L)
        );
        when(repo.countOverlaps(100L, in, out)).thenReturn(0L);
        when(repo.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(500L);
            return b;
        });

        ResponseEntity<?> response = controller.book(userAuth, new BookingController.BookingRequest(100L, in, out));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Booking saved = (Booking) response.getBody();
        assertThat(saved).isNotNull();
        assertThat(saved.getStatus()).isEqualTo("CONFIRMED");
        assertThat(saved.getTotalAmount()).isEqualTo(7500.0);
        assertThat(saved.getUserId()).isEqualTo(10L);
    }

    @Test
    void createBookingRejectsMissingUserOrMissingRoom() {
        LocalDate in = LocalDate.now().plusDays(2);
        LocalDate out = LocalDate.now().plusDays(4);

        Request req = Request.create(Request.HttpMethod.GET, "/api/users/10/email-details", Map.of(), null, new RequestTemplate());
        when(userClient.getUserEmailDetails(10L))
                .thenThrow(new FeignException.NotFound("Not found", req, null, null));

        ResponseEntity<?> userMissing = controller.book(userAuth, new BookingController.BookingRequest(100L, in, out));
        assertThat(userMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        doReturn(new UserClient.UserEmailDTO(10L, "Guest", "user1@starlight.com"))
                .when(userClient).getUserEmailDetails(10L);
        when(roomIntegrationService.getRoom(999L)).thenReturn(null);

        ResponseEntity<?> roomMissing = controller.book(userAuth, new BookingController.BookingRequest(999L, in, out));
        assertThat(roomMissing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void createBookingPreventsOverlappingConfirmedBookingsAndUnavailableRooms() {
        LocalDate in = LocalDate.now().plusDays(5);
        LocalDate out = LocalDate.now().plusDays(7);

        when(userClient.getUserEmailDetails(10L)).thenReturn(new UserClient.UserEmailDTO(10L, "Guest", "user1@starlight.com"));
        when(roomIntegrationService.getRoom(100L)).thenReturn(
                new RoomClient.RoomDTO(100L, "101", "DELUXE", 2500.0, 2, "AVAILABLE", "Sea View", 1L)
        );
        when(repo.countOverlaps(100L, in, out)).thenReturn(1L);

        ResponseEntity<?> conflict = controller.book(userAuth, new BookingController.BookingRequest(100L, in, out));
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(repo, never()).save(any());

        when(roomIntegrationService.getRoom(101L)).thenReturn(
                new RoomClient.RoomDTO(101L, "102", "DELUXE", 2500.0, 2, "MAINTENANCE", "Repair", 1L)
        );
        ResponseEntity<?> unavail = controller.book(userAuth, new BookingController.BookingRequest(101L, in, out));
        assertThat(unavail.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void rejectsInvalidBookingRequests() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalDate nextWeek = LocalDate.now().plusDays(7);

        assertThat(controller.book(userAuth, null).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(controller.book(userAuth, new BookingController.BookingRequest(1L, nextWeek, tomorrow)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(controller.book(userAuth, new BookingController.BookingRequest(1L, tomorrow, tomorrow)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(controller.book(userAuth, new BookingController.BookingRequest(1L, yesterday, tomorrow)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void searchAvailableRoomsFiltersOutBookedAndUnavailable() {
        LocalDate in = LocalDate.now().plusDays(3);
        LocalDate out = LocalDate.now().plusDays(5);

        RoomClient.RoomDTO r1 = new RoomClient.RoomDTO(1L, "101", "DELUXE", 2000.0, 2, "AVAILABLE", "", 1L);
        RoomClient.RoomDTO r2 = new RoomClient.RoomDTO(2L, "102", "SUITE", 4000.0, 4, "AVAILABLE", "", 1L);
        RoomClient.RoomDTO r3 = new RoomClient.RoomDTO(3L, "103", "DELUXE", 2000.0, 2, "MAINTENANCE", "", 1L);

        when(roomIntegrationService.getAllRooms()).thenReturn(List.of(r1, r2, r3));
        when(repo.countOverlaps(1L, in, out)).thenReturn(0L);
        when(repo.countOverlaps(2L, in, out)).thenReturn(1L);

        List<RoomClient.RoomDTO> available = controller.searchAvailableRooms(in, out);
        assertThat(available).extracting(RoomClient.RoomDTO::id).containsExactly(1L);
    }

    @Test
    void getBookingsByUserAndPreventUnauthorizedAccess() {
        Booking b = new Booking();
        b.setId(55L);
        b.setUserId(10L);
        b.setRoomId(100L);
        b.setStatus("CONFIRMED");

        when(repo.findByUserId(10L)).thenReturn(List.of(b));
        when(repo.findById(55L)).thenReturn(Optional.of(b));

        assertThat(controller.my(userAuth)).hasSize(1);
        assertThat(controller.get(userAuth, 55L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(controller.get(adminAuth, 55L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(controller.get(otherUserAuth, 55L).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void cancelBookingSucceedsForOwnerAndRejectsUnauthorizedOrAlreadyCancelled() {
        Booking b = new Booking();
        b.setId(55L);
        b.setUserId(10L);
        b.setRoomId(100L);
        b.setStatus("CONFIRMED");

        when(repo.findById(55L)).thenReturn(Optional.of(b));
        when(repo.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(controller.cancel(otherUserAuth, 55L).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<?> cancelled = controller.cancel(userAuth, 55L);
        assertThat(cancelled.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((Booking) cancelled.getBody()).getStatus()).isEqualTo("CANCELLED");

        ResponseEntity<?> secondCancel = controller.cancel(userAuth, 55L);
        assertThat(secondCancel.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void adminEndpointsRejectNonAdmin() {
        assertThatThrownBy(() -> controller.allForAdmin(userAuth))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));

        when(repo.findAll()).thenReturn(List.of());
        assertThat(controller.allForAdmin(adminAuth)).isEmpty();
    }

    private String token(String email, String role, Long userId) {
        SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
        Date now = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("userId", userId)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 3600_000L))
                .signWith(key)
                .compact();
    }
}
