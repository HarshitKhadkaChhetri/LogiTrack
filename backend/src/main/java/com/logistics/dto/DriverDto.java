package com.logistics.dto;

import com.logistics.entity.Driver;
import com.logistics.entity.DriverAvailability;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class DriverDto {

    private DriverDto() {
    }

    /** availabilityStatus is optional on create (defaults to AVAILABLE). */
    public record Request(
            @NotBlank(message = "driverCode is required")
            @Size(max = 30, message = "driverCode must be at most 30 characters") String driverCode,
            @NotBlank(message = "fullName is required")
            @Size(max = 100, message = "fullName must be at most 100 characters") String fullName,
            @NotBlank(message = "phone is required")
            @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "phone must contain 7-20 digits, spaces, + or -") String phone,
            @NotBlank(message = "licenceNumber is required")
            @Size(max = 40, message = "licenceNumber must be at most 40 characters") String licenceNumber,
            DriverAvailability availabilityStatus) {
    }

    public record Response(
            Long driverId,
            String driverCode,
            String fullName,
            String phone,
            String licenceNumber,
            DriverAvailability availabilityStatus) {

        public static Response from(Driver d) {
            return new Response(d.getDriverId(), d.getDriverCode(), d.getFullName(), d.getPhone(),
                    d.getLicenceNumber(), d.getAvailabilityStatus());
        }
    }
}
