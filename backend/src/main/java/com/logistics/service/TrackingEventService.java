package com.logistics.service;

import com.logistics.dto.TrackingEventDto;
import com.logistics.entity.Hub;
import com.logistics.entity.Shipment;
import com.logistics.entity.ShipmentStatus;
import com.logistics.entity.TrackingEvent;
import com.logistics.exception.BadRequestException;
import com.logistics.exception.BusinessRuleException;
import com.logistics.exception.ResourceNotFoundException;
import com.logistics.repository.HubRepository;
import com.logistics.repository.ShipmentRepository;
import com.logistics.repository.TrackingEventRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tracking events are append-only. Changes to existing events are only possible as an explicit
 * "correction" that carries a correction remark, and the whole history must stay valid afterwards.
 */
@Service
public class TrackingEventService {

    private final TrackingEventRepository eventRepository;
    private final ShipmentRepository shipmentRepository;
    private final HubRepository hubRepository;
    private final ShipmentService shipmentService;

    public TrackingEventService(TrackingEventRepository eventRepository, ShipmentRepository shipmentRepository,
                                HubRepository hubRepository, ShipmentService shipmentService) {
        this.eventRepository = eventRepository;
        this.shipmentRepository = shipmentRepository;
        this.hubRepository = hubRepository;
        this.shipmentService = shipmentService;
    }

    @Transactional(readOnly = true)
    public List<TrackingEventDto.Response> findAll(Long shipmentId) {
        List<TrackingEvent> events = shipmentId == null
                ? eventRepository.findAllByOrderByEventDateTimeDescEventIdDesc()
                : eventRepository.findByShipmentShipmentIdOrderByEventDateTimeAscEventIdAsc(shipmentId);
        return events.stream().map(TrackingEventDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public TrackingEventDto.Response findById(Long id) {
        return TrackingEventDto.Response.from(getEntity(id));
    }

    @Transactional
    public TrackingEventDto.Response create(TrackingEventDto.Request r) {
        Shipment shipment = shipmentRepository.findById(r.shipmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id " + r.shipmentId()));

        ShipmentStatus current = shipment.getShipmentStatus();
        if (current.isTerminal()) {
            throw new BusinessRuleException("Shipment " + shipment.getTrackingNumber() + " is already " + current
                    + "; no further tracking events can be recorded. "
                    + "Use a correction (PUT /api/tracking-events/{id}) if an earlier event was wrong.");
        }

        Hub hub = findHub(r.hubId());
        LocalDateTime when = r.eventDateTime() != null ? r.eventDateTime() : LocalDateTime.now();
        if (when.toLocalDate().isBefore(shipment.getCreatedDate())) {
            throw new BadRequestException("eventDateTime cannot be earlier than the shipment creation date ("
                    + shipment.getCreatedDate() + ")");
        }

        Optional<TrackingEvent> latest = eventRepository
                .findTopByShipmentShipmentIdOrderByEventDateTimeDescEventIdDesc(shipment.getShipmentId());
        if (latest.isPresent() && when.isBefore(latest.get().getEventDateTime())) {
            throw new BusinessRuleException("eventDateTime is earlier than the latest recorded event ("
                    + latest.get().getEventDateTime() + "); tracking events are append-only");
        }

        if (!current.canMoveTo(r.eventStatus())) {
            throw new BusinessRuleException("Invalid status transition: " + current + " -> " + r.eventStatus());
        }

        TrackingEvent event = new TrackingEvent();
        event.setShipment(shipment);
        event.setEventDateTime(when);
        event.setEventStatus(r.eventStatus());
        event.setHub(hub);
        event.setRemarks(blankToNull(r.remarks()));
        event.setUpdatedBy(r.updatedBy().trim());
        TrackingEvent saved = eventRepository.save(event);

        shipmentService.applyStatus(shipment, r.eventStatus());
        return TrackingEventDto.Response.from(saved);
    }

    /** Correction of an existing event (PUT). A correction remark is mandatory. */
    @Transactional
    public TrackingEventDto.Response correct(Long id, TrackingEventDto.CorrectionRequest r) {
        TrackingEvent event = getEntity(id);
        Shipment shipment = event.getShipment();
        Hub hub = findHub(r.hubId());

        if (r.eventDateTime().toLocalDate().isBefore(shipment.getCreatedDate())) {
            throw new BadRequestException("eventDateTime cannot be earlier than the shipment creation date ("
                    + shipment.getCreatedDate() + ")");
        }

        String base = r.remarks() != null && !r.remarks().isBlank() ? r.remarks().trim()
                : (event.getRemarks() == null ? "" : event.getRemarks());
        String note = (base.isEmpty() ? "" : base + " ")
                + "[CORRECTION by " + r.updatedBy().trim() + ": " + r.correctionRemark().trim() + "]";

        event.setEventDateTime(r.eventDateTime());
        event.setEventStatus(r.eventStatus());
        event.setHub(hub);
        event.setRemarks(note.length() > 1000 ? note.substring(0, 1000) : note);
        event.setUpdatedBy(r.updatedBy().trim());

        // The query below flushes the change, so the re-read history includes the corrected event.
        List<TrackingEvent> history = eventRepository
                .findByShipmentShipmentIdOrderByEventDateTimeAscEventIdAsc(shipment.getShipmentId());
        ShipmentStatus resulting = validateSequence(history);
        shipmentService.applyStatus(shipment, resulting);
        return TrackingEventDto.Response.from(event);
    }

    /** Deleting is treated as a correction and therefore also needs a correction remark. */
    @Transactional
    public void delete(Long id, String correctionRemark) {
        if (correctionRemark == null || correctionRemark.isBlank()) {
            throw new BadRequestException("correctionRemark is required to remove a tracking event");
        }
        TrackingEvent event = getEntity(id);
        Shipment shipment = event.getShipment();

        List<TrackingEvent> remaining = eventRepository
                .findByShipmentShipmentIdOrderByEventDateTimeAscEventIdAsc(shipment.getShipmentId())
                .stream().filter(e -> !e.getEventId().equals(id)).toList();
        ShipmentStatus resulting = validateSequence(remaining);

        eventRepository.delete(event);
        shipmentService.applyStatus(shipment, resulting);
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Walks the (chronological) history and checks every transition. Returns the status the
     * shipment must have after the last event (BOOKED when there are no events).
     */
    private ShipmentStatus validateSequence(List<TrackingEvent> chronological) {
        ShipmentStatus current = ShipmentStatus.BOOKED;
        for (TrackingEvent e : chronological) {
            if (current.isTerminal()) {
                throw new BusinessRuleException("Rejected: the change would leave events recorded after the "
                        + "shipment was already " + current);
            }
            if (!current.canMoveTo(e.getEventStatus())) {
                throw new BusinessRuleException("Rejected: the change would create an invalid status transition "
                        + current + " -> " + e.getEventStatus());
            }
            current = e.getEventStatus();
        }
        return current;
    }

    private TrackingEvent getEntity(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tracking event not found with id " + id));
    }

    private Hub findHub(Long hubId) {
        if (hubId == null) {
            return null;
        }
        return hubRepository.findById(hubId)
                .orElseThrow(() -> new ResourceNotFoundException("Hub not found with id " + hubId));
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
