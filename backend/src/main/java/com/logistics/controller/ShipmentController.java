package com.logistics.controller;

import com.logistics.dto.ShipmentDto;
import com.logistics.dto.ShipmentSearchCriteria;
import com.logistics.entity.ShipmentStatus;
import com.logistics.service.ShipmentService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

    private final ShipmentService service;

    public ShipmentController(ShipmentService service) {
        this.service = service;
    }

    /** List / search shipments. Every query parameter is optional and they can be combined. */
    @GetMapping
    public List<ShipmentDto.Response> search(
            @RequestParam(required = false) String trackingNumber,
            @RequestParam(required = false) ShipmentStatus status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long driverId,
            @RequestParam(required = false) Long originHubId,
            @RequestParam(required = false) Long destinationHubId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedDeliveryDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedTo) {
        return service.search(new ShipmentSearchCriteria(trackingNumber, status, customerId, driverId,
                originHubId, destinationHubId, city, createdDate, createdFrom, createdTo,
                expectedDeliveryDate, expectedFrom, expectedTo));
    }

    @GetMapping("/{id}")
    public ShipmentDto.Response getById(@PathVariable Long id) {
        return service.findById(id);
    }

    /** Complete tracking history of a shipment, oldest event first. */
    @GetMapping("/{trackingNumber}/timeline")
    public ShipmentDto.Timeline timeline(@PathVariable String trackingNumber) {
        return service.timeline(trackingNumber);
    }

    @PostMapping
    public ResponseEntity<ShipmentDto.Response> create(@Valid @RequestBody ShipmentDto.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public ShipmentDto.Response update(@PathVariable Long id, @Valid @RequestBody ShipmentDto.Request request) {
        return service.update(id, request);
    }

    /** Convenience endpoint: assign (or replace) the driver of a shipment. */
    @PutMapping("/{id}/driver/{driverId}")
    public ShipmentDto.Response assignDriver(@PathVariable Long id, @PathVariable Long driverId) {
        return service.assignDriver(id, driverId);
    }

    @DeleteMapping("/{id}/driver")
    public ShipmentDto.Response unassignDriver(@PathVariable Long id) {
        return service.unassignDriver(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
