package com.logistics.entity;

public enum ShipmentStatus {
    BOOKED, PICKED_UP, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, DELAYED, CANCELLED;

    /** DELIVERED and CANCELLED are final states. */
    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }

    /** Defines which status may follow this one in the tracking history. */
    public boolean canMoveTo(ShipmentStatus next) {
        return switch (this) {
            case BOOKED -> next == BOOKED || next == PICKED_UP || next == DELAYED || next == CANCELLED;
            case PICKED_UP -> next == IN_TRANSIT || next == DELAYED || next == CANCELLED;
            case IN_TRANSIT -> next == IN_TRANSIT || next == OUT_FOR_DELIVERY || next == DELAYED || next == CANCELLED;
            case OUT_FOR_DELIVERY -> next == DELIVERED || next == IN_TRANSIT || next == DELAYED || next == CANCELLED;
            case DELAYED -> next != BOOKED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
