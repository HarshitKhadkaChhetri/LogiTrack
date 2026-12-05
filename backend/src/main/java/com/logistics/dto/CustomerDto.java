package com.logistics.dto;

import com.logistics.entity.Customer;
import com.logistics.entity.CustomerType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class CustomerDto {

    private CustomerDto() {
    }

    public record Request(
            @NotBlank(message = "customerCode is required")
            @Size(max = 30, message = "customerCode must be at most 30 characters") String customerCode,
            @NotBlank(message = "name is required")
            @Size(max = 100, message = "name must be at most 100 characters") String name,
            @NotBlank(message = "phone is required")
            @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "phone must contain 7-20 digits, spaces, + or -") String phone,
            @NotBlank(message = "email is required")
            @Email(message = "email must be a valid email address")
            @Size(max = 120, message = "email must be at most 120 characters") String email,
            @NotNull(message = "customerType is required (INDIVIDUAL or CORPORATE)") CustomerType customerType) {
    }

    public record Response(
            Long customerId,
            String customerCode,
            String name,
            String phone,
            String email,
            CustomerType customerType) {

        public static Response from(Customer c) {
            return new Response(c.getCustomerId(), c.getCustomerCode(), c.getName(), c.getPhone(),
                    c.getEmail(), c.getCustomerType());
        }
    }
}
