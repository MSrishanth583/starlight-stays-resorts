package com.starlight.booking.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@FeignClient(name="room-service",contextId = "roomClient")
public interface RoomClient {
 @GetMapping("/api/rooms/{id}") RoomDTO getRoom(@PathVariable("id") Long id);
 @GetMapping("/api/rooms") List<RoomDTO> getAllRooms();
 record RoomDTO(Long id,String roomNumber,String roomType,double price,int capacity,String status,String description,Long propertyId){}
}
