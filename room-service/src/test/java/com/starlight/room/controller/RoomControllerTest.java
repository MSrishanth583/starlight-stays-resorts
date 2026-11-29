package com.starlight.room.controller;

import com.starlight.room.entity.Room;
import com.starlight.room.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomControllerTest {
    private final List<Room> rooms = new ArrayList<>();
    private RoomController controller;

    @BeforeEach void setUp() {
        rooms.clear();
        RoomRepository repository = (RoomRepository) Proxy.newProxyInstance(RoomRepository.class.getClassLoader(),
                new Class<?>[]{RoomRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "save" -> { Room room = (Room) args[0]; if (room.getId() == null) room.setId((long) rooms.size() + 1); rooms.add(room); yield room; }
                    case "findAll" -> new ArrayList<>(rooms);
                    case "findByStatusIgnoreCase" -> rooms.stream().filter(r -> r.getStatus().equalsIgnoreCase((String) args[0])).toList();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        controller = new RoomController(repository, new RestTemplate());
    }

    @Test void createPersistsValidRoom() {
        Room saved = controller.create(room("A-12", "DELUXE", 120.0, 2, 7L, "AVAILABLE"));
        assertEquals(1L, saved.getId());
        assertEquals(1, rooms.size());
    }

    @Test void createRejectsInvalidRoomFields() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.create(room("A-12", "DELUXE", 120.0, 0, 7L, "AVAILABLE")));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertTrue(rooms.isEmpty());
    }

    @Test void searchFiltersByPropertyTypePriceCapacityAndAvailability() {
        Room match = room("A-12", "DELUXE", 120.0, 3, 7L, "AVAILABLE");
        controller.create(match);
        controller.create(room("A-13", "DELUXE", 120.0, 1, 7L, "AVAILABLE"));
        controller.create(room("A-14", "DELUXE", 120.0, 3, 7L, "MAINTENANCE"));

        List<Room> result = controller.search(null, 7L, "deluxe", 100.0, 150.0, 2);

        assertEquals(List.of(match), result);
    }

    @Test void availabilityReturnsAvailableRoomsOnly() {
        Room available = room("A-12", "DELUXE", 120.0, 2, 7L, "AVAILABLE");
        controller.create(available);
        controller.create(room("A-13", "DELUXE", 120.0, 2, 7L, "MAINTENANCE"));

        assertEquals(List.of(available), controller.availability());
    }

    private Room room(String number, String type, double price, int capacity, Long propertyId, String status) {
        Room room = new Room(); room.setRoomNumber(number); room.setRoomType(type); room.setPrice(price);
        room.setCapacity(capacity); room.setPropertyId(propertyId); room.setStatus(status); return room;
    }
}
