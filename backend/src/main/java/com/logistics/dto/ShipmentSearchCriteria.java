package com.logistics.dto;

import com.logistics.entity.ShipmentStatus;
import java.time.LocalDate;

public record ShipmentSearchCriteria(
        String trackingNumber,
        ShipmentStatus status,
        Long customerId,
        Long driverId,
        Long originHubId,
        Long destinationHubId,
        String city,
        LocalDate createdDate,
        LocalDate createdFrom,
        LocalDate createdTo,
        LocalDate expectedDeliveryDate,
        LocalDate expectedFrom,
        LocalDate expectedTo) {
}
