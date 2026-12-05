package com.logistics.dto;

import com.logistics.entity.Driver;
import com.logistics.entity.Shipment;
import com.logistics.entity.ShipmentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ShipmentDto {

    private ShipmentDto() {
    }

    /**
     * Used for both POST and PUT. driverId is optional (on PUT, null means "leave the driver unchanged").
     */
    public record Request(
            @NotNull(message = "customerId is required") Long customerId,
            Long driverId,
            @NotNull(message = "originHubId is required") Long originHubId,
            @NotNull(message = "destinationHubId is required") Long destinationHubId,
            @NotNull(message = "expectedDeliveryDate is required (yyyy-MM-dd)") LocalDate expectedDeliveryDate,
            @NotNull(message = "weight is required")
            @DecimalMin(value = "0.0", inclusive = false, message = "weight must be greater than 0")
            @Digits(integer = 8, fraction = 2, message = "weight must have at most 8 integer and 2 decimal digits") BigDecimal weight,
            @NotBlank(message = "deliveryAddress is required")
            @Size(max = 255, message = "deliveryAddress must be at most 255 characters") String deliveryAddress,
            @NotBlank(message = "destinationCity is required")
            @Size(max = 100, message = "destinationCity must be at most 100 characters") String destinationCity) {
    }

    public record Response(
            Long shipmentId,
            String trackingNumber,
            Long customerId,
            String customerName,
            Long driverId,
            String driverName,
            Long originHubId,
            String originHubName,
            Long destinationHubId,
            String destinationHubName,
            LocalDate createdDate,
            LocalDate expectedDeliveryDate,
            ShipmentStatus shipmentStatus,
            BigDecimal weight,
            String deliveryAddress,
            String destinationCity,
            boolean overdue) {

        public static Response from(Shipment s) {
            Driver d = s.getDriver();
            boolean overdue = !s.getShipmentStatus().isTerminal()
                    && s.getExpectedDeliveryDate().isBefore(LocalDate.now());
            return new Response(
                    s.getShipmentId(),
                    s.getTrackingNumber(),
                    s.getCustomer().getCustomerId(),
                    s.getCustomer().getName(),
                    d == null ? null : d.getDriverId(),
                    d == null ? null : d.getFullName(),
                    s.getOriginHub().getHubId(),
                    s.getOriginHub().getHubName(),
                    s.getDestinationHub().getHubId(),
                    s.getDestinationHub().getHubName(),
                    s.getCreatedDate(),
                    s.getExpectedDeliveryDate(),
                    s.getShipmentStatus(),
                    s.getWeight(),
                    s.getDeliveryAddress(),
                    s.getDestinationCity(),
                    overdue);
        }
    }

    public record Timeline(
            String trackingNumber,
            ShipmentStatus shipmentStatus,
            String originHubName,
            String destinationHubName,
            LocalDate expectedDeliveryDate,
            List<TrackingEventDto.Response> events) {
    }
}
