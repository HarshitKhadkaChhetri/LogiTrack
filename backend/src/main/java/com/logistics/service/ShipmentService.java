package com.logistics.service;

import com.logistics.dto.ShipmentDto;
import com.logistics.dto.ShipmentSearchCriteria;
import com.logistics.dto.TrackingEventDto;
import com.logistics.entity.Customer;
import com.logistics.entity.Driver;
import com.logistics.entity.DriverAvailability;
import com.logistics.entity.Hub;
import com.logistics.entity.Shipment;
import com.logistics.entity.ShipmentStatus;
import com.logistics.exception.BadRequestException;
import com.logistics.exception.BusinessRuleException;
import com.logistics.exception.ResourceNotFoundException;
import com.logistics.repository.CustomerRepository;
import com.logistics.repository.DriverRepository;
import com.logistics.repository.HubRepository;
import com.logistics.repository.ShipmentRepository;
import com.logistics.repository.ShipmentSpecifications;
import com.logistics.repository.TrackingEventRepository;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShipmentService {

    static final Set<ShipmentStatus> TERMINAL = EnumSet.of(ShipmentStatus.DELIVERED, ShipmentStatus.CANCELLED);
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final ShipmentRepository shipmentRepository;
    private final CustomerRepository customerRepository;
    private final DriverRepository driverRepository;
    private final HubRepository hubRepository;
    private final TrackingEventRepository trackingEventRepository;
    private final SecureRandom random = new SecureRandom();

    public ShipmentService(ShipmentRepository shipmentRepository, CustomerRepository customerRepository,
                           DriverRepository driverRepository, HubRepository hubRepository,
                           TrackingEventRepository trackingEventRepository) {
        this.shipmentRepository = shipmentRepository;
        this.customerRepository = customerRepository;
        this.driverRepository = driverRepository;
        this.hubRepository = hubRepository;
        this.trackingEventRepository = trackingEventRepository;
    }

    // ------------------------------------------------------------------ queries

    @Transactional(readOnly = true)
    public List<ShipmentDto.Response> search(ShipmentSearchCriteria criteria) {
        return shipmentRepository
                .findAll(ShipmentSpecifications.from(criteria), Sort.by(Sort.Direction.DESC, "shipmentId"))
                .stream().map(ShipmentDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public ShipmentDto.Response findById(Long id) {
        return ShipmentDto.Response.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public ShipmentDto.Timeline timeline(String trackingNumber) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shipment not found with tracking number " + trackingNumber));
        List<TrackingEventDto.Response> events = trackingEventRepository
                .findByShipmentShipmentIdOrderByEventDateTimeAscEventIdAsc(shipment.getShipmentId())
                .stream().map(TrackingEventDto.Response::from).toList();
        return new ShipmentDto.Timeline(shipment.getTrackingNumber(), shipment.getShipmentStatus(),
                shipment.getOriginHub().getHubName(), shipment.getDestinationHub().getHubName(),
                shipment.getExpectedDeliveryDate(), events);
    }

    // ------------------------------------------------------------------ commands

    @Transactional
    public ShipmentDto.Response create(ShipmentDto.Request r) {
        Customer customer = findCustomer(r.customerId());
        Hub origin = findHub(r.originHubId(), "Origin hub");
        Hub destination = findHub(r.destinationHubId(), "Destination hub");

        LocalDate today = LocalDate.now();
        if (r.expectedDeliveryDate().isBefore(today)) {
            throw new BadRequestException(
                    "expectedDeliveryDate cannot be earlier than the shipment creation date (" + today + ")");
        }

        Shipment shipment = new Shipment();
        shipment.setTrackingNumber(generateTrackingNumber());
        shipment.setCustomer(customer);
        shipment.setOriginHub(origin);
        shipment.setDestinationHub(destination);
        shipment.setCreatedDate(today);
        shipment.setExpectedDeliveryDate(r.expectedDeliveryDate());
        shipment.setShipmentStatus(ShipmentStatus.BOOKED);
        shipment.setWeight(r.weight());
        shipment.setDeliveryAddress(r.deliveryAddress().trim());
        shipment.setDestinationCity(r.destinationCity().trim());

        if (r.driverId() != null) {
            Driver driver = findDriver(r.driverId());
            ensureAvailable(driver);
            driver.setAvailabilityStatus(DriverAvailability.BUSY);
            shipment.setDriver(driver);
        }
        return ShipmentDto.Response.from(shipmentRepository.save(shipment));
    }

    @Transactional
    public ShipmentDto.Response update(Long id, ShipmentDto.Request r) {
        Shipment shipment = getEntity(id);
        ensureModifiable(shipment);

        Customer customer = findCustomer(r.customerId());
        Hub origin = findHub(r.originHubId(), "Origin hub");
        Hub destination = findHub(r.destinationHubId(), "Destination hub");
        if (r.expectedDeliveryDate().isBefore(shipment.getCreatedDate())) {
            throw new BadRequestException("expectedDeliveryDate cannot be earlier than the shipment creation date ("
                    + shipment.getCreatedDate() + ")");
        }

        shipment.setCustomer(customer);
        shipment.setOriginHub(origin);
        shipment.setDestinationHub(destination);
        shipment.setExpectedDeliveryDate(r.expectedDeliveryDate());
        shipment.setWeight(r.weight());
        shipment.setDeliveryAddress(r.deliveryAddress().trim());
        shipment.setDestinationCity(r.destinationCity().trim());
        if (r.driverId() != null) {
            assignDriverInternal(shipment, r.driverId());
        }
        return ShipmentDto.Response.from(shipmentRepository.save(shipment));
    }

    @Transactional
    public ShipmentDto.Response assignDriver(Long shipmentId, Long driverId) {
        Shipment shipment = getEntity(shipmentId);
        ensureModifiable(shipment);
        assignDriverInternal(shipment, driverId);
        return ShipmentDto.Response.from(shipmentRepository.save(shipment));
    }

    @Transactional
    public ShipmentDto.Response unassignDriver(Long shipmentId) {
        Shipment shipment = getEntity(shipmentId);
        ensureModifiable(shipment);
        Driver old = shipment.getDriver();
        if (old == null) {
            throw new BusinessRuleException("Shipment " + shipment.getTrackingNumber() + " has no driver assigned");
        }
        shipment.setDriver(null);
        shipmentRepository.saveAndFlush(shipment);
        releaseIfIdle(old, shipment.getShipmentId());
        return ShipmentDto.Response.from(shipment);
    }

    @Transactional
    public void delete(Long id) {
        Shipment shipment = getEntity(id);
        if (trackingEventRepository.existsByShipmentShipmentId(id)) {
            throw new BusinessRuleException("Shipment " + shipment.getTrackingNumber()
                    + " has tracking history and cannot be deleted");
        }
        Driver driver = shipment.getDriver();
        if (driver != null) {
            releaseIfIdle(driver, id);
        }
        shipmentRepository.delete(shipment);
    }

    // ------------------------------------------------- shared with TrackingEventService

    /**
     * Sets the shipment status (derived from its latest tracking event) and keeps the
     * assigned driver's availability consistent with it.
     */
    @Transactional
    public void applyStatus(Shipment shipment, ShipmentStatus status) {
        shipment.setShipmentStatus(status);
        Driver driver = shipment.getDriver();
        if (driver != null) {
            if (status.isTerminal()) {
                releaseIfIdle(driver, shipment.getShipmentId());
            } else if (driver.getAvailabilityStatus() == DriverAvailability.AVAILABLE) {
                driver.setAvailabilityStatus(DriverAvailability.BUSY);
            }
        }
        shipmentRepository.save(shipment);
    }

    // ------------------------------------------------------------------ helpers

    private void assignDriverInternal(Shipment shipment, Long driverId) {
        Driver newDriver = findDriver(driverId);
        Driver old = shipment.getDriver();
        if (old != null && old.getDriverId().equals(driverId)) {
            return; // already assigned
        }
        ensureAvailable(newDriver);
        newDriver.setAvailabilityStatus(DriverAvailability.BUSY);
        shipment.setDriver(newDriver);
        if (old != null) {
            shipmentRepository.saveAndFlush(shipment);
            releaseIfIdle(old, shipment.getShipmentId());
        }
    }

    /** Marks the driver AVAILABLE again if he/she has no other active shipment. */
    private void releaseIfIdle(Driver driver, Long excludeShipmentId) {
        long active = shipmentRepository.countActiveForDriver(driver.getDriverId(), excludeShipmentId, TERMINAL);
        if (active == 0 && driver.getAvailabilityStatus() == DriverAvailability.BUSY) {
            driver.setAvailabilityStatus(DriverAvailability.AVAILABLE);
        }
    }

    private void ensureAvailable(Driver driver) {
        if (driver.getAvailabilityStatus() != DriverAvailability.AVAILABLE) {
            throw new BusinessRuleException("Driver " + driver.getDriverCode() + " is not available (status: "
                    + driver.getAvailabilityStatus() + ")");
        }
    }

    private void ensureModifiable(Shipment shipment) {
        if (shipment.getShipmentStatus().isTerminal()) {
            throw new BusinessRuleException("Shipment " + shipment.getTrackingNumber() + " is already "
                    + shipment.getShipmentStatus() + " and can no longer be modified");
        }
    }

    private Shipment getEntity(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id " + id));
    }

    private Customer findCustomer(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id " + id));
    }

    private Driver findDriver(Long id) {
        return driverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with id " + id));
    }

    private Hub findHub(Long id, String label) {
        return hubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(label + " not found with id " + id));
    }

    /** Format: TRK + yyyyMMdd + '-' + 6 random characters, e.g. TRK20261205-K7QX2M. */
    private String generateTrackingNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String candidate;
        do {
            StringBuilder sb = new StringBuilder("TRK").append(datePart).append('-');
            for (int i = 0; i < 6; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            candidate = sb.toString();
        } while (shipmentRepository.existsByTrackingNumber(candidate));
        return candidate;
    }
}
