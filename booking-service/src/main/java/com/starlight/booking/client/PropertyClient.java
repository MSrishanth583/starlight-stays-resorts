
package com.starlight.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "property-service", contextId = "propertyClient")
public interface PropertyClient {

    @GetMapping("/api/properties/{id}")
    PropertyDTO getProperty(@PathVariable("id") Long id);

    record PropertyDTO(
            Long id,
            String name,
            String location,
            String address,
            String contactNumber,
            String description,
            boolean active
    ) {}
}
