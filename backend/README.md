# Logistics Shipment and Delivery Tracking System: Backend

Spring Boot 3 (Java 17+) REST API with Spring Data JPA, Hibernate and MySQL 8. Built for an Angular frontend and Postman testing.

## 1. Prerequisites
- JDK 17 or later
- Maven 3.8+
- MySQL 8 running locally

## 2. Database setup
The app creates the database (`createDatabaseIfNotExist=true`) and all tables on first start (`ddl-auto=update`). Data survives restarts.

Optional manual setup: run `database/schema.sql` in MySQL, then start the app with `DDL_AUTO=none`.

Credentials come from environment variables (defaults in brackets):

| Variable | Meaning |
|---|---|
| `DB_URL` | JDBC URL (`jdbc:mysql://localhost:3306/logistics_db?...`) |
| `DB_USERNAME` | MySQL user (`root`) |
| `DB_PASSWORD` | MySQL password (`root`) |
| `DDL_AUTO` | Hibernate DDL mode (`update`) |
| `CORS_ORIGINS` | Allowed Angular origins (`http://localhost:4200`) |
| `SERVER_PORT` | HTTP port (`8080`) |

## 3. Run
```bash
export DB_USERNAME=root
export DB_PASSWORD=your_password      # Windows PowerShell: $env:DB_PASSWORD="your_password"
mvn spring-boot:run
```
API base URL: `http://localhost:8080/api`

To verify persistence: create a customer, stop the app, start it again, `GET /api/customers`. The record is still there.

## 4. Package layout (`com.logistics`)
`config` (CORS), `controller` (REST only), `service` (all business rules), `repository` (Spring Data), `entity` (5 JPA entities and enums), `dto` (request/response records with validation), `exception` (custom exceptions and `@RestControllerAdvice`).

## 5. Endpoints
CRUD (GET list, GET by id, POST, PUT, DELETE) for `/api/customers`, `/api/drivers`, `/api/hubs`, `/api/shipments`, `/api/tracking-events`.

| Extra endpoint | Purpose |
|---|---|
| `GET /api/shipments/{trackingNumber}/timeline` | Full history, oldest event first |
| `PUT /api/shipments/{id}/driver/{driverId}` | Assign or replace the driver |
| `DELETE /api/shipments/{id}/driver` | Unassign the driver |
| `GET /api/tracking-events?shipmentId=1` | Events of one shipment |
| `GET /api/dashboard/summary` | Counts for the dashboard |
| `GET /api/dashboard/overdue-shipments` | Overdue shipments |

Shipment search (all optional, combinable): `trackingNumber` (partial match), `status`, `customerId`, `driverId`, `originHubId`, `destinationHubId`, `city` (destination city), `createdDate`, `createdFrom`, `createdTo`, `expectedDeliveryDate`, `expectedFrom`, `expectedTo` (dates as `yyyy-MM-dd`).
Examples: `/api/shipments?status=IN_TRANSIT`, `/api/shipments?trackingNumber=TRK2026`, `/api/shipments?status=DELAYED&city=Bangalore`.

Status codes: 200, 201, 204, 400 (validation, bad input), 404, 409 (duplicate or business-rule conflict), 405, 415, 500.

## 6. Business rules (all enforced in the service layer)
- Shipment needs an existing customer, origin hub and destination hub. Driver is optional.
- Only `AVAILABLE` drivers can be assigned. Assigning sets the driver `BUSY`. When the shipment becomes `DELIVERED` or `CANCELLED` the driver is `AVAILABLE` again (unless busy with another active shipment).
- Tracking number is generated (`TRK20261205-K7QX2M`); `createdDate` is set to today; expected date must not be before the creation date; weight must be greater than 0.
- Duplicate customer/driver/hub codes, licence numbers and tracking numbers are rejected (409).
- Customers, drivers and hubs referenced by shipments (or events, for hubs) cannot be deleted. Shipments with tracking history cannot be deleted.
- Shipment status always equals the status of its latest tracking event (`BOOKED` when there are no events). Status is changed only through tracking events, not through `PUT /api/shipments`.
- Events are append-only: a new event cannot be dated before the latest one, and `DELIVERED` / `CANCELLED` shipments accept no new events.
- Corrections: `PUT /api/tracking-events/{id}` requires `correctionRemark`, and `DELETE /api/tracking-events/{id}?correctionRemark=...` requires it too. The full history is re-validated and the shipment status is re-synchronised; invalid results are rejected.
- Allowed status transitions:

| From | Allowed next |
|---|---|
| BOOKED | BOOKED, PICKED_UP, DELAYED, CANCELLED |
| PICKED_UP | IN_TRANSIT, DELAYED, CANCELLED |
| IN_TRANSIT | IN_TRANSIT, OUT_FOR_DELIVERY, DELAYED, CANCELLED |
| OUT_FOR_DELIVERY | DELIVERED, IN_TRANSIT, DELAYED, CANCELLED |
| DELAYED | any except BOOKED |
| DELIVERED, CANCELLED | none |

- Overdue = expected delivery date before today and status not `DELIVERED` / `CANCELLED`.

## 7. Sample JSON

Customer (`POST /api/customers`):
```json
{ "customerCode": "CUST001", "name": "Asha Rao", "phone": "9876543210", "email": "asha@example.com", "customerType": "INDIVIDUAL" }
```
Response 201: same fields plus `"customerId": 1`. `customerType`: `INDIVIDUAL` or `CORPORATE`.

Driver (`POST /api/drivers`, `availabilityStatus` optional: `AVAILABLE`, `BUSY`, `OFF_DUTY`):
```json
{ "driverCode": "DRV001", "fullName": "Ravi Kumar", "phone": "9123456780", "licenceNumber": "KA01-2020-0001", "availabilityStatus": "AVAILABLE" }
```

Hub (`POST /api/hubs`):
```json
{ "hubCode": "HUB-MUM", "hubName": "Mumbai Central Hub", "city": "Mumbai", "address": "Andheri East, Mumbai", "contactNumber": "02212345678" }
```

Shipment (`POST /api/shipments`; `driverId` optional):
```json
{ "customerId": 1, "driverId": null, "originHubId": 1, "destinationHubId": 2, "expectedDeliveryDate": "2026-12-20",
  "weight": 12.5, "deliveryAddress": "221B Baker Street, Indiranagar", "destinationCity": "Bangalore" }
```
Response 201:
```json
{ "shipmentId": 1, "trackingNumber": "TRK20261205-K7QX2M", "customerId": 1, "customerName": "Asha Rao",
  "driverId": null, "driverName": null, "originHubId": 1, "originHubName": "Mumbai Central Hub",
  "destinationHubId": 2, "destinationHubName": "Bangalore Hub", "createdDate": "2026-12-05",
  "expectedDeliveryDate": "2026-12-20", "shipmentStatus": "BOOKED", "weight": 12.5,
  "deliveryAddress": "221B Baker Street, Indiranagar", "destinationCity": "Bangalore", "overdue": false }
```

Tracking event (`POST /api/tracking-events`; `eventDateTime` defaults to now, `hubId` optional):
```json
{ "shipmentId": 1, "eventStatus": "PICKED_UP", "hubId": 1, "remarks": "Picked up from sender", "updatedBy": "ops.user" }
```
Response 201:
```json
{ "eventId": 1, "shipmentId": 1, "trackingNumber": "TRK20261205-K7QX2M", "eventDateTime": "2026-12-05T10:15:30.123",
  "eventStatus": "PICKED_UP", "hubId": 1, "hubName": "Mumbai Central Hub", "remarks": "Picked up from sender", "updatedBy": "ops.user" }
```

Correction (`PUT /api/tracking-events/1`):
```json
{ "eventDateTime": "2026-12-05T10:15:30", "eventStatus": "PICKED_UP", "hubId": 1, "remarks": "Picked up from sender",
  "updatedBy": "supervisor", "correctionRemark": "Wrong hub was selected" }
```

Timeline (`GET /api/shipments/TRK20261205-K7QX2M/timeline`):
```json
{ "trackingNumber": "TRK20261205-K7QX2M", "shipmentStatus": "IN_TRANSIT", "originHubName": "Mumbai Central Hub",
  "destinationHubName": "Bangalore Hub", "expectedDeliveryDate": "2026-12-20", "events": [ { "eventId": 1, "...": "..." } ] }
```

Dashboard (`GET /api/dashboard/summary`):
```json
{ "totalShipments": 10, "totalCustomers": 4, "totalDrivers": 3, "totalHubs": 3, "inTransitShipments": 2,
  "outForDeliveryShipments": 1, "deliveredShipments": 4, "delayedShipments": 1, "bookedShipments": 2,
  "pickedUpShipments": 0, "cancelledShipments": 0, "overdueShipments": 1 }
```

Error format (never contains stack traces):
```json
{ "timestamp": "2026-12-05T10:20:00", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/shipments", "validationErrors": { "weight": "weight must be greater than 0" } }
```

## 8. Testing with Postman
1. Import `postman/Logistics-Tracking.postman_collection.json`.
2. Collection variable `baseUrl` is `http://localhost:8080`. Other variables (ids, tracking number) are filled automatically by test scripts.
3. Run the folders in order with the Collection Runner or click through them: **1 Setup**, **2 Shipment lifecycle**, **3 Search and dashboard**, **4 CRUD**, **5 Negative tests**. Every request asserts its expected status code.
4. Codes use `{{$timestamp}}`, so the collection can be re-run without duplicate errors.
5. Id variables are sent as strings (`"customerId": "1"`); Jackson converts them to numbers.

## 9. Angular notes
- CORS allows `http://localhost:4200` for `/api/**` (change via `CORS_ORIGINS`).
- Dates are ISO strings: `yyyy-MM-dd` for dates, `yyyy-MM-ddTHH:mm:ss` for date-times.
- Responses are flat DTOs, so there is no JSON recursion from entity relationships.
