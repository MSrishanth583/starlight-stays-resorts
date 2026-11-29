package com.starlight.booking.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;
@FeignClient(name="property-service", contextId = "propertyStatsClient")
public interface PropertyStatsClient {
 @GetMapping("/api/properties/internal/count") Map<String,Long> countProperties();
}
