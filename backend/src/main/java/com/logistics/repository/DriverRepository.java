package com.logistics.repository;

import com.logistics.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    boolean existsByDriverCode(String driverCode);

    boolean existsByDriverCodeAndDriverIdNot(String driverCode, Long driverId);

    boolean existsByLicenceNumber(String licenceNumber);

    boolean existsByLicenceNumberAndDriverIdNot(String licenceNumber, Long driverId);
}
