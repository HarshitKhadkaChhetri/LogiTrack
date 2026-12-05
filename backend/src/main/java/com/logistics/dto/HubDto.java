package com.logistics.dto;

import com.logistics.entity.Hub;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class HubDto {

    private HubDto() {
    }

    public record Request(
            @NotBlank(message = "hubCode is required")
            @Size(max = 30, message = "hubCode must be at most 30 characters") String hubCode,
            @NotBlank(message = "hubName is required")
            @Size(max = 100, message = "hubName must be at most 100 characters") String hubName,
            @NotBlank(message = "city is required")
            @Size(max = 100, message = "city must be at most 100 characters") String city,
            @NotBlank(message = "address is required")
            @Size(max = 255, message = "address must be at most 255 characters") String address,
            @NotBlank(message = "contactNumber is required")
            @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "contactNumber must contain 7-20 digits, spaces, + or -") String contactNumber) {
    }

    public record Response(
            Long hubId,
            String hubCode,
            String hubName,
            String city,
            String address,
            String contactNumber) {

        public static Response from(Hub h) {
            return new Response(h.getHubId(), h.getHubCode(), h.getHubName(), h.getCity(), h.getAddress(),
                    h.getContactNumber());
        }
    }
}
