package com.logistics.repository;

import com.logistics.dto.ShipmentSearchCriteria;
import com.logistics.entity.Shipment;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Builds dynamic shipment queries from optional search parameters. */
public final class ShipmentSpecifications {

    private ShipmentSpecifications() {
    }

    public static Specification<Shipment> from(ShipmentSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();

            if (hasText(c.trackingNumber())) {
                p.add(cb.like(cb.lower(root.get("trackingNumber")),
                        "%" + c.trackingNumber().trim().toLowerCase() + "%"));
            }
            if (c.status() != null) {
                p.add(cb.equal(root.get("shipmentStatus"), c.status()));
            }
            if (c.customerId() != null) {
                p.add(cb.equal(root.get("customer").get("customerId"), c.customerId()));
            }
            if (c.driverId() != null) {
                p.add(cb.equal(root.get("driver").get("driverId"), c.driverId()));
            }
            if (c.originHubId() != null) {
                p.add(cb.equal(root.get("originHub").get("hubId"), c.originHubId()));
            }
            if (c.destinationHubId() != null) {
                p.add(cb.equal(root.get("destinationHub").get("hubId"), c.destinationHubId()));
            }
            if (hasText(c.city())) {
                p.add(cb.equal(cb.lower(root.get("destinationCity")), c.city().trim().toLowerCase()));
            }
            if (c.createdDate() != null) {
                p.add(cb.equal(root.get("createdDate"), c.createdDate()));
            }
            if (c.createdFrom() != null) {
                p.add(cb.greaterThanOrEqualTo(root.get("createdDate"), c.createdFrom()));
            }
            if (c.createdTo() != null) {
                p.add(cb.lessThanOrEqualTo(root.get("createdDate"), c.createdTo()));
            }
            if (c.expectedDeliveryDate() != null) {
                p.add(cb.equal(root.get("expectedDeliveryDate"), c.expectedDeliveryDate()));
            }
            if (c.expectedFrom() != null) {
                p.add(cb.greaterThanOrEqualTo(root.get("expectedDeliveryDate"), c.expectedFrom()));
            }
            if (c.expectedTo() != null) {
                p.add(cb.lessThanOrEqualTo(root.get("expectedDeliveryDate"), c.expectedTo()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
