package com.logistics.service;

import com.logistics.dto.DashboardDto;
import com.logistics.dto.ShipmentDto;
import com.logistics.entity.ShipmentStatus;
import com.logistics.repository.CustomerRepository;
import com.logistics.repository.DriverRepository;
import com.logistics.repository.HubRepository;
import com.logistics.repository.ShipmentRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final ShipmentRepository shipmentRepository;
    private final CustomerRepository customerRepository;
    private final DriverRepository driverRepository;
    private final HubRepository hubRepository;

    public DashboardService(ShipmentRepository shipmentRepository, CustomerRepository customerRepository,
                            DriverRepository driverRepository, HubRepository hubRepository) {
        this.shipmentRepository = shipmentRepository;
        this.customerRepository = customerRepository;
        this.driverRepository = driverRepository;
        this.hubRepository = hubRepository;
    }

    @Transactional(readOnly = true)
    public DashboardDto.Summary summary() {
        long overdue = shipmentRepository.countByExpectedDeliveryDateBeforeAndShipmentStatusNotIn(
                LocalDate.now(), ShipmentService.TERMINAL);
        return new DashboardDto.Summary(
                shipmentRepository.count(),
                customerRepository.count(),
                driverRepository.count(),
                hubRepository.count(),
                shipmentRepository.countByShipmentStatus(ShipmentStatus.IN_TRANSIT),
                shipmentRepository.countByShipmentStatus(ShipmentStatus.OUT_FOR_DELIVERY),
                shipmentRepository.countByShipmentStatus(ShipmentStatus.DELIVERED),
                shipmentRepository.countByShipmentStatus(ShipmentStatus.DELAYED),
                shipmentRepository.countByShipmentStatus(ShipmentStatus.BOOKED),
                shipmentRepository.countByShipmentStatus(ShipmentStatus.PICKED_UP),
                shipmentRepository.countByShipmentStatus(ShipmentStatus.CANCELLED),
                overdue);
    }

    /** Expected delivery date has passed and the shipment is neither DELIVERED nor CANCELLED. */
    @Transactional(readOnly = true)
    public List<ShipmentDto.Response> overdueShipments() {
        return shipmentRepository
                .findByExpectedDeliveryDateBeforeAndShipmentStatusNotInOrderByExpectedDeliveryDateAsc(
                        LocalDate.now(), ShipmentService.TERMINAL)
                .stream().map(ShipmentDto.Response::from).toList();
    }
}
