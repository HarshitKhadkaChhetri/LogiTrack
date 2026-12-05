package com.logistics.dto;

public final class DashboardDto {

    private DashboardDto() {
    }

    public record Summary(
            long totalShipments,
            long totalCustomers,
            long totalDrivers,
            long totalHubs,
            long inTransitShipments,
            long outForDeliveryShipments,
            long deliveredShipments,
            long delayedShipments,
            long bookedShipments,
            long pickedUpShipments,
            long cancelledShipments,
            long overdueShipments) {
    }
}
