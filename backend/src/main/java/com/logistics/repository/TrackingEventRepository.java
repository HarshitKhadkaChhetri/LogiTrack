package com.logistics.repository;

import com.logistics.entity.TrackingEvent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {

    List<TrackingEvent> findByShipmentShipmentIdOrderByEventDateTimeAscEventIdAsc(Long shipmentId);

    List<TrackingEvent> findAllByOrderByEventDateTimeDescEventIdDesc();

    Optional<TrackingEvent> findTopByShipmentShipmentIdOrderByEventDateTimeDescEventIdDesc(Long shipmentId);

    boolean existsByShipmentShipmentId(Long shipmentId);

    boolean existsByHubHubId(Long hubId);
}
