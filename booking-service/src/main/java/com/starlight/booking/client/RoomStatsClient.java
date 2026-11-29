package com.starlight.booking.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="room-service", contextId = "roomStatsClient")
public interface RoomStatsClient {
 @GetMapping("/api/rooms/internal/count") Map<String,Long> countRooms();
}
