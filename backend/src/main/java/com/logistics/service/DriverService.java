package com.logistics.service;

import com.logistics.dto.DriverDto;
import com.logistics.entity.Driver;
import com.logistics.entity.DriverAvailability;
import com.logistics.entity.ShipmentStatus;
import com.logistics.exception.BusinessRuleException;
import com.logistics.exception.DuplicateResourceException;
import com.logistics.exception.ResourceNotFoundException;
import com.logistics.repository.DriverRepository;
import com.logistics.repository.ShipmentRepository;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DriverService {

    private static final Set<ShipmentStatus> TERMINAL = EnumSet.of(ShipmentStatus.DELIVERED, ShipmentStatus.CANCELLED);

    private final DriverRepository driverRepository;
    private final ShipmentRepository shipmentRepository;

    public DriverService(DriverRepository driverRepository, ShipmentRepository shipmentRepository) {
        this.driverRepository = driverRepository;
        this.shipmentRepository = shipmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DriverDto.Response> findAll() {
        return driverRepository.findAll(Sort.by("driverId")).stream().map(DriverDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public DriverDto.Response findById(Long id) {
        return DriverDto.Response.from(getEntity(id));
    }

    @Transactional
    public DriverDto.Response create(DriverDto.Request request) {
        String code = request.driverCode().trim();
        String licence = request.licenceNumber().trim();
        if (driverRepository.existsByDriverCode(code)) {
            throw new DuplicateResourceException("Driver code '" + code + "' already exists");
        }
        if (driverRepository.existsByLicenceNumber(licence)) {
            throw new DuplicateResourceException("Licence number '" + licence + "' already exists");
        }
        Driver driver = new Driver();
        apply(driver, request, code, licence);
        driver.setAvailabilityStatus(request.availabilityStatus() != null
                ? request.availabilityStatus() : DriverAvailability.AVAILABLE);
        return DriverDto.Response.from(driverRepository.save(driver));
    }

    @Transactional
    public DriverDto.Response update(Long id, DriverDto.Request request) {
        Driver driver = getEntity(id);
        String code = request.driverCode().trim();
        String licence = request.licenceNumber().trim();
        if (driverRepository.existsByDriverCodeAndDriverIdNot(code, id)) {
            throw new DuplicateResourceException("Driver code '" + code + "' already exists");
        }
        if (driverRepository.existsByLicenceNumberAndDriverIdNot(licence, id)) {
            throw new DuplicateResourceException("Licence number '" + licence + "' already exists");
        }
        DriverAvailability requested = request.availabilityStatus();
        if (requested != null && requested != driver.getAvailabilityStatus()) {
            long active = shipmentRepository.countActiveForDriver(id, -1L, TERMINAL);
            if (requested == DriverAvailability.AVAILABLE && active > 0) {
                throw new BusinessRuleException("Driver " + driver.getDriverCode()
                        + " still has active shipments and cannot be marked AVAILABLE");
            }
            driver.setAvailabilityStatus(requested);
        }
        apply(driver, request, code, licence);
        return DriverDto.Response.from(driverRepository.save(driver));
    }

    @Transactional
    public void delete(Long id) {
        Driver driver = getEntity(id);
        if (shipmentRepository.existsByDriverDriverId(id)) {
            throw new BusinessRuleException("Driver " + driver.getDriverCode()
                    + " cannot be deleted because shipments reference this driver");
        }
        driverRepository.delete(driver);
    }

    private Driver getEntity(Long id) {
        return driverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with id " + id));
    }

    private void apply(Driver driver, DriverDto.Request r, String code, String licence) {
        driver.setDriverCode(code);
        driver.setFullName(r.fullName().trim());
        driver.setPhone(r.phone().trim());
        driver.setLicenceNumber(licence);
    }
}
