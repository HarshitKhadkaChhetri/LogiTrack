package com.logistics.controller;

import com.logistics.dto.DashboardDto;
import com.logistics.dto.ShipmentDto;
import com.logistics.service.DashboardService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public DashboardDto.Summary summary() {
        return service.summary();
    }

    @GetMapping("/overdue-shipments")
    public List<ShipmentDto.Response> overdueShipments() {
        return service.overdueShipments();
    }
}
