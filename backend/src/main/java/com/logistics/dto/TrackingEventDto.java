package com.logistics.dto;

import com.logistics.entity.Hub;
import com.logistics.entity.ShipmentStatus;
import com.logistics.entity.TrackingEvent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class TrackingEventDto {

    private TrackingEventDto() {
    }

    /** Append a new tracking event. eventDateTime defaults to "now" when omitted; hubId is optional. */
    public record Request(
            @NotNull(message = "shipmentId is required") Long shipmentId,
            LocalDateTime eventDateTime,
            @NotNull(message = "eventStatus is required") ShipmentStatus eventStatus,
            Long hubId,
            @Size(max = 500, message = "remarks must be at most 500 characters") String remarks,
            @NotBlank(message = "updatedBy is required")
            @Size(max = 100, message = "updatedBy must be at most 100 characters") String updatedBy) {
    }

    /** Correct an existing event. correctionRemark is mandatory. */
    public record CorrectionRequest(
            @NotNull(message = "eventDateTime is required") LocalDateTime eventDateTime,
            @NotNull(message = "eventStatus is required") ShipmentStatus eventStatus,
            Long hubId,
            @Size(max = 500, message = "remarks must be at most 500 characters") String remarks,
            @NotBlank(message = "updatedBy is required")
            @Size(max = 100, message = "updatedBy must be at most 100 characters") String updatedBy,
            @NotBlank(message = "correctionRemark is required when correcting a tracking event")
            @Size(max = 300, message = "correctionRemark must be at most 300 characters") String correctionRemark) {
    }

    public record Response(
            Long eventId,
            Long shipmentId,
            String trackingNumber,
            LocalDateTime eventDateTime,
            ShipmentStatus eventStatus,
            Long hubId,
            String hubName,
            String remarks,
            String updatedBy) {

        public static Response from(TrackingEvent e) {
            Hub hub = e.getHub();
            return new Response(e.getEventId(), e.getShipment().getShipmentId(),
                    e.getShipment().getTrackingNumber(), e.getEventDateTime(), e.getEventStatus(),
                    hub == null ? null : hub.getHubId(), hub == null ? null : hub.getHubName(),
                    e.getRemarks(), e.getUpdatedBy());
        }
    }
}
