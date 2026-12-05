package com.logistics.controller;

import com.logistics.dto.TrackingEventDto;
import com.logistics.service.TrackingEventService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/tracking-events")
public class TrackingEventController {

    private final TrackingEventService service;

    public TrackingEventController(TrackingEventService service) {
        this.service = service;
    }

    @GetMapping
    public List<TrackingEventDto.Response> getAll(@RequestParam(required = false) Long shipmentId) {
        return service.findAll(shipmentId);
    }

    @GetMapping("/{id}")
    public TrackingEventDto.Response getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<TrackingEventDto.Response> create(@Valid @RequestBody TrackingEventDto.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    /** Correction of an existing event; body must contain a correctionRemark. */
    @PutMapping("/{id}")
    public TrackingEventDto.Response correct(@PathVariable Long id,
                                             @Valid @RequestBody TrackingEventDto.CorrectionRequest request) {
        return service.correct(id, request);
    }

    /** Removal is a correction too: ?correctionRemark=... is mandatory. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @RequestParam String correctionRemark) {
        service.delete(id, correctionRemark);
        return ResponseEntity.noContent().build();
    }
}
