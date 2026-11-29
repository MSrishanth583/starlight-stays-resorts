package com.starlight.booking.service;

import com.starlight.booking.client.RoomClient;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoomIntegrationService {

    private final RoomClient roomClient;

    public RoomIntegrationService(RoomClient roomClient) {
        this.roomClient = roomClient;
    }

    @CircuitBreaker(name = "roomService", fallbackMethod = "getRoomFallback")
    public RoomClient.RoomDTO getRoom(Long roomId) {
        try {
            return roomClient.getRoom(roomId);
        } catch (FeignException.NotFound ex) {
            return null;
        }
    }

    public RoomClient.RoomDTO getRoomFallback(Long roomId, Throwable exception) {
        return new RoomClient.RoomDTO(
                roomId,
                "UNKNOWN",
                "UNKNOWN",
                0.0,
                0,
                "SERVICE_UNAVAILABLE",
                "Room Service is currently unavailable",
                null
        );
    }

    @CircuitBreaker(name = "roomService", fallbackMethod = "getAllRoomsFallback")
    public List<RoomClient.RoomDTO> getAllRooms() {
        return roomClient.getAllRooms();
    }

    public List<RoomClient.RoomDTO> getAllRoomsFallback(Throwable exception) {
        return null;
    }
}
