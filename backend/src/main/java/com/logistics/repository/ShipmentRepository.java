package com.logistics.repository;

import com.logistics.entity.Shipment;
import com.logistics.entity.ShipmentStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShipmentRepository extends JpaRepository<Shipment, Long>, JpaSpecificationExecutor<Shipment> {

    Optional<Shipment> findByTrackingNumber(String trackingNumber);

    boolean existsByTrackingNumber(String trackingNumber);

    boolean existsByCustomerCustomerId(Long customerId);

    boolean existsByDriverDriverId(Long driverId);

    @Query("select count(s) > 0 from Shipment s where s.originHub.hubId = :hubId or s.destinationHub.hubId = :hubId")
    boolean existsByHub(@Param("hubId") Long hubId);

    long countByShipmentStatus(ShipmentStatus status);

    long countByExpectedDeliveryDateBeforeAndShipmentStatusNotIn(LocalDate date, Collection<ShipmentStatus> statuses);

    List<Shipment> findByExpectedDeliveryDateBeforeAndShipmentStatusNotInOrderByExpectedDeliveryDateAsc(
            LocalDate date, Collection<ShipmentStatus> statuses);

    @Query("select count(s) from Shipment s where s.driver.driverId = :driverId "
            + "and s.shipmentId <> :excludeId and s.shipmentStatus not in :terminal")
    long countActiveForDriver(@Param("driverId") Long driverId,
                              @Param("excludeId") Long excludeId,
                              @Param("terminal") Collection<ShipmentStatus> terminal);
}
