
package com.starlight.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", contextId = "userClient")
public interface UserClient {

    @GetMapping("/api/users/{id}/email-details")
    UserEmailDTO getUserEmailDetails(@PathVariable("id") Long id);

    record UserEmailDTO(Long id, String name, String email) {}
}
