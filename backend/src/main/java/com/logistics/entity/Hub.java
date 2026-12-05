package com.logistics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "hubs",
        uniqueConstraints = @UniqueConstraint(name = "uk_hubs_code", columnNames = "hub_code"))
public class Hub {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hub_id")
    private Long hubId;

    @Column(name = "hub_code", nullable = false, length = 30)
    private String hubCode;

    @Column(name = "hub_name", nullable = false, length = 100)
    private String hubName;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Column(name = "contact_number", nullable = false, length = 20)
    private String contactNumber;

    @OneToMany(mappedBy = "originHub")
    private List<Shipment> originShipments = new ArrayList<>();

    @OneToMany(mappedBy = "destinationHub")
    private List<Shipment> destinationShipments = new ArrayList<>();

    @OneToMany(mappedBy = "hub")
    private List<TrackingEvent> trackingEvents = new ArrayList<>();

    public Long getHubId() {
        return hubId;
    }

    public void setHubId(Long hubId) {
        this.hubId = hubId;
    }

    public String getHubCode() {
        return hubCode;
    }

    public void setHubCode(String hubCode) {
        this.hubCode = hubCode;
    }

    public String getHubName() {
        return hubName;
    }

    public void setHubName(String hubName) {
        this.hubName = hubName;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public List<Shipment> getOriginShipments() {
        return originShipments;
    }

    public void setOriginShipments(List<Shipment> originShipments) {
        this.originShipments = originShipments;
    }

    public List<Shipment> getDestinationShipments() {
        return destinationShipments;
    }

    public void setDestinationShipments(List<Shipment> destinationShipments) {
        this.destinationShipments = destinationShipments;
    }

    public List<TrackingEvent> getTrackingEvents() {
        return trackingEvents;
    }

    public void setTrackingEvents(List<TrackingEvent> trackingEvents) {
        this.trackingEvents = trackingEvents;
    }

}
