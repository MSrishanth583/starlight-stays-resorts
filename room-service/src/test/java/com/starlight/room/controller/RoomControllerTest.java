package com.starlight.room.controller;

import com.starlight.room.entity.Room;
import com.starlight.room.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomControllerTest {

    @Mock
    private RoomRepository repo;

    @Mock
    private RestTemplate restTemplate;

    private RoomController controller;

    @BeforeEach
    void setUp() {
        controller = new RoomController(repo, restTemplate, "http://property-service");
    }

    @Test
    void createRoomValidatesAndSaves() {
        Room valid = room(null, "101", "DELUXE", 4500.0, 2, "AVAILABLE", 1L);
        Room saved = room(1L, "101", "DELUXE", 4500.0, 2, "AVAILABLE", 1L);
        when(repo.save(valid)).thenReturn(saved);

        Room result = controller.create(valid);
        assertThat(result.getId()).isEqualTo(1L);

        Room invalid = room(null, "102", "DELUXE", -10.0, 0, "AVAILABLE", 1L);
        assertThatThrownBy(() -> controller.create(invalid))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void retrieveAndUpdateRoom() {
        Room r1 = room(1L, "101", "DELUXE", 4500.0, 2, "AVAILABLE", 1L);
        when(repo.findAll()).thenReturn(List.of(r1));
        when(repo.findById(1L)).thenReturn(Optional.of(r1));
        when(repo.findById(99L)).thenReturn(Optional.empty());
        when(repo.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(controller.all()).hasSize(1);
        assertThat(controller.get(1L).getRoomNumber()).isEqualTo("101");
        assertThatThrownBy(() -> controller.get(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));

        Room updateInput = room(null, "101A", "SUITE", 8000.0, 4, "MAINTENANCE", 2L);
        Room updated = controller.update(1L, updateInput);
        assertThat(updated.getRoomType()).isEqualTo("SUITE");
        assertThat(updated.getPrice()).isEqualTo(8000.0);
        assertThat(updated.getStatus()).isEqualTo("MAINTENANCE");
    }

    @Test
    void availabilityReturnsOnlyAvailableRooms() {
        Room avail = room(1L, "101", "DELUXE", 3000.0, 2, "AVAILABLE", 1L);
        when(repo.findByStatusIgnoreCase("AVAILABLE")).thenReturn(List.of(avail));

        List<Room> result = controller.availability();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRoomNumber()).isEqualTo("101");
    }

    @Test
    void searchFiltersByPropertyTypePriceCapacityAndStatus() {
        Room r1 = room(1L, "101", "DELUXE", 3500.0, 2, "AVAILABLE", 10L);
        Room r2 = room(2L, "102", "SUITE", 9000.0, 4, "AVAILABLE", 10L);
        Room r3 = room(3L, "103", "DELUXE", 3200.0, 2, "MAINTENANCE", 10L);
        Room r4 = room(4L, "201", "DELUXE", 4000.0, 3, "AVAILABLE", 20L);
        when(repo.findAll()).thenReturn(List.of(r1, r2, r3, r4));

        List<Room> filtered = controller.search(null, 10L, "DELUXE", 3000.0, 5000.0, 2);
        assertThat(filtered).extracting(Room::getId).containsExactly(1L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchByLocationCallsPropertyServiceAndHandlesUnavailable() {
        Room r1 = room(1L, "101", "DELUXE", 3500.0, 2, "AVAILABLE", 10L);
        Room r2 = room(2L, "201", "DELUXE", 3500.0, 2, "AVAILABLE", 20L);
        when(repo.findAll()).thenReturn(List.of(r1, r2));

        RoomController.PropertyResponse prop = new RoomController.PropertyResponse();
        prop.setId(10L);
        when(restTemplate.exchange(
                eq("http://property-service/api/properties/search?location=Goa"),
                eq(HttpMethod.GET),
                isNull(),
                any(ParameterizedTypeReference.class)
        )).thenReturn(ResponseEntity.ok(List.of(prop)));

        List<Room> goaRooms = controller.search("Goa", null, null, null, null, null);
        assertThat(goaRooms).extracting(Room::getId).containsExactly(1L);

        when(restTemplate.exchange(
                anyString(),
                eq(HttpMethod.GET),
                isNull(),
                any(ParameterizedTypeReference.class)
        )).thenThrow(new RestClientException("Down"));

        assertThatThrownBy(() -> controller.search("Goa", null, null, null, null, null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    private Room room(Long id, String num, String type, double price, int cap, String status, Long propId) {
        Room r = new Room();
        r.setId(id);
        r.setRoomNumber(num);
        r.setRoomType(type);
        r.setPrice(price);
        r.setCapacity(cap);
        r.setStatus(status);
        r.setPropertyId(propId);
        return r;
    }
}
