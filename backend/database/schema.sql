-- Logistics Shipment and Delivery Tracking System - MySQL 8 schema (InnoDB)
-- OPTIONAL: Hibernate creates these tables automatically (spring.jpa.hibernate.ddl-auto=update).
-- If you run this script manually, start the app with DDL_AUTO=none (or validate).

CREATE DATABASE IF NOT EXISTS logistics_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE logistics_db;

CREATE TABLE IF NOT EXISTS customers (
    customer_id   BIGINT       NOT NULL AUTO_INCREMENT,
    customer_code VARCHAR(30)  NOT NULL,
    name          VARCHAR(100) NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    email         VARCHAR(120) NOT NULL,
    customer_type VARCHAR(20)  NOT NULL,
    PRIMARY KEY (customer_id),
    CONSTRAINT uk_customers_code UNIQUE (customer_code)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS drivers (
    driver_id           BIGINT       NOT NULL AUTO_INCREMENT,
    driver_code         VARCHAR(30)  NOT NULL,
    full_name           VARCHAR(100) NOT NULL,
    phone               VARCHAR(20)  NOT NULL,
    licence_number      VARCHAR(40)  NOT NULL,
    availability_status VARCHAR(20)  NOT NULL,
    PRIMARY KEY (driver_id),
    CONSTRAINT uk_drivers_code UNIQUE (driver_code),
    CONSTRAINT uk_drivers_licence UNIQUE (licence_number)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS hubs (
    hub_id         BIGINT       NOT NULL AUTO_INCREMENT,
    hub_code       VARCHAR(30)  NOT NULL,
    hub_name       VARCHAR(100) NOT NULL,
    city           VARCHAR(100) NOT NULL,
    address        VARCHAR(255) NOT NULL,
    contact_number VARCHAR(20)  NOT NULL,
    PRIMARY KEY (hub_id),
    CONSTRAINT uk_hubs_code UNIQUE (hub_code)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS shipments (
    shipment_id            BIGINT        NOT NULL AUTO_INCREMENT,
    tracking_number        VARCHAR(30)   NOT NULL,
    customer_id            BIGINT        NOT NULL,
    driver_id              BIGINT        NULL,
    origin_hub_id          BIGINT        NOT NULL,
    destination_hub_id     BIGINT        NOT NULL,
    created_date           DATE          NOT NULL,
    expected_delivery_date DATE          NOT NULL,
    shipment_status        VARCHAR(30)   NOT NULL,
    weight                 DECIMAL(10,2) NOT NULL,
    delivery_address       VARCHAR(255)  NOT NULL,
    destination_city       VARCHAR(100)  NOT NULL,
    PRIMARY KEY (shipment_id),
    CONSTRAINT uk_shipments_tracking UNIQUE (tracking_number),
    CONSTRAINT fk_shipments_customer        FOREIGN KEY (customer_id)        REFERENCES customers (customer_id),
    CONSTRAINT fk_shipments_driver          FOREIGN KEY (driver_id)          REFERENCES drivers (driver_id),
    CONSTRAINT fk_shipments_origin_hub      FOREIGN KEY (origin_hub_id)      REFERENCES hubs (hub_id),
    CONSTRAINT fk_shipments_destination_hub FOREIGN KEY (destination_hub_id) REFERENCES hubs (hub_id),
    CONSTRAINT chk_shipments_weight CHECK (weight > 0),
    INDEX idx_shipments_status (shipment_status),
    INDEX idx_shipments_expected (expected_delivery_date)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS tracking_events (
    event_id        BIGINT        NOT NULL AUTO_INCREMENT,
    shipment_id     BIGINT        NOT NULL,
    event_date_time DATETIME(6)   NOT NULL,
    event_status    VARCHAR(30)   NOT NULL,
    hub_id          BIGINT        NULL,
    remarks         VARCHAR(1000) NULL,
    updated_by      VARCHAR(100)  NOT NULL,
    PRIMARY KEY (event_id),
    CONSTRAINT fk_events_shipment FOREIGN KEY (shipment_id) REFERENCES shipments (shipment_id),
    CONSTRAINT fk_events_hub      FOREIGN KEY (hub_id)      REFERENCES hubs (hub_id),
    INDEX idx_events_shipment_time (shipment_id, event_date_time)
) ENGINE = InnoDB;
