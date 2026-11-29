package com.starlight.booking.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="user-service", contextId = "userStatsClient")
public interface UserStatsClient {
 @GetMapping("/api/auth/internal/count") Map<String,Long> countUsers();
}
