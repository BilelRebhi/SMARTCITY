# MS4 — EcoCity & Environmental Monitoring

**Owner:** Isra Zguir
**Backend folder:** `Backend/ecocity-service` (port `8084`)
**Database:** `ecocity_db` (PostgreSQL + PostGIS), owned only by MS4
**Status:** Design for session 4; the Spring Boot project contains the entities, enums and Spring Data repositories, and `Frontend/ecocity-web` holds the Angular skeleton (models and API services). The REST controllers, business services and events are not implemented yet.

## Purpose

EcoCity monitors air quality and noise across the neighborhoods of the city. Virtual monitoring stations
record simulated readings, configured thresholds detect abnormal values, and pollution alerts,
dashboards and environmental reports help citizens and municipal staff understand local conditions.

## Actors

| Actor | Role in MS4 |
|---|---|
| Municipality Responsible (Admin) | Set up monitoring: creates virtual stations per zone, sets air-quality and noise limits, activates / deactivates stations |
| Municipality Agent | Monitor & act: watches dashboards and charts, acknowledges / resolves alerts, generates environmental reports |
| Citizen | Stay informed: checks air and noise in their zone, compares neighborhoods, views history and trends |

## Main functionalities

1. Manage monitoring stations per zone (create, list, activate / deactivate).
2. Record readings: simulated every 5 minutes (`samplingIntervalSec = 300`) or posted manually.
3. Track indicators: `PM2_5`, `PM10`, `NO2`, `CO2`, `NOISE_DB`.
4. Configure thresholds per indicator with a severity (`LOW`, `MEDIUM`, `HIGH`).
5. Raise pollution alerts automatically when a reading exceeds an active threshold.
6. Acknowledge and resolve alerts (`OPEN → ACKNOWLEDGED → RESOLVED`).
7. View reading history by station, indicator and period.
8. Compare zones (average and maximum values).
9. Environmental dashboard and reports per zone and period.

## Class diagram

![MS4 class diagram](Diagrams/ms4-ecocity-class-diagram.png)

| Class | Responsibility |
|---|---|
| `Zone` | City neighborhood; `boundary` stored as a PostGIS polygon |
| `MonitoringStation` | Virtual station in a zone; `generateReading()` produces simulated values |
| `Measurement` | One simulated reading (indicator, value, unit, time, quality); `validate()` checks it |
| `Threshold` | Maximum allowed value for an indicator, with its severity |
| `PollutionAlert` | Created when a measurement exceeds a threshold; `acknowledge()` / `resolve()` |
| `EnvReport` | Average and maximum values for a zone over a period |

Enumerations: `Indicator`, `StationStatus`, `MeasurementQuality`, `AlertSeverity`, `AlertStatus`.

## Monitoring workflow

1. Every 5 minutes, each `ACTIVE` station generates a reading (or a reading is posted to `POST /api/measurements`).
2. MS4 validates the value, unit and timestamp, and sets its quality (`VALID`, `SUSPECT`, `INVALID`).
   Invalid input is rejected with `400`.
3. The reading is stored and compared with the active threshold of its indicator.
4. If the value is over the limit, a `PollutionAlert` is created with status `OPEN`.
   Only one open alert is kept per station and indicator.
5. MS4 publishes the `PollutionAlertRaised` event to RabbitMQ.
6. A municipality agent acknowledges, then resolves the alert; MS4 publishes `PollutionAlertResolved`.

## API contract

All routes go through the API Gateway.

| Method | Endpoint | Description | Status codes |
|---|---|---|---|
| GET | `/api/stations` | List stations (zone, status) | `200 OK` |
| POST | `/api/stations` | Create a virtual station | `201 Created`, `400`, `409` code already exists |
| POST | `/api/measurements` | Record a simulated reading | `201 Created`, `400` invalid value / unit, `404` unknown station |
| GET | `/api/stations/{id}/measurements` | History and trends of a station | `200 OK`, `404 Not Found` |
| PUT | `/api/thresholds/{id}` | Configure a limit | `200 OK`, `400`, `404` |
| PUT | `/api/alerts/{id}/status` | Acknowledge / resolve an alert | `200 OK`, `400`, `404` |
| GET | `/api/zones/compare` | Compare neighborhoods | `200 OK`, `400 Bad Request` |
| POST | `/api/reports` | Generate a report | `201 Created`, `400` |

## Events (asynchronous, RabbitMQ)

Exchange `ecocity.events` (topic).

| Event | Routing key | Payload | Consumers |
|---|---|---|---|
| `PollutionAlertRaised` | `ecocity.alert.raised` | `eventId`, `alertId`, `stationId`, `zoneId`, `indicator`, `value`, `thresholdValue`, `unit`, `severity`, `triggeredAt` | MS2 (`HIGH` alerts → urban incident), MS3 (traffic-related peaks: `NO2`, `PM10`, `NOISE_DB`) |
| `PollutionAlertResolved` | `ecocity.alert.resolved` | `eventId`, `alertId`, `zoneId`, `resolvedAt` | MS2, MS3 (close the related follow-up) |

Example message:

```json
{
  "eventId": "6f1c2a9e-3b7d-4c11-9a52-1e0f4d2b7c88",
  "alertId": 42,
  "stationId": 7,
  "zoneId": 3,
  "indicator": "PM10",
  "value": 98.4,
  "thresholdValue": 50.0,
  "unit": "µg/m³",
  "severity": "HIGH",
  "triggeredAt": "2026-11-19T08:15:00Z"
}
```

## Interactions with other microservices

| Interaction | Type | Why | Failure handling |
|---|---|---|---|
| MS4 → MS1 (Citizen) | REST / OpenFeign (synchronous) | Get the citizen's neighborhood (zone) for their dashboard; the data is owned by MS1 and needed right away | Timeout (3 s), 2 retries; fallback: city-wide data or a zone chosen manually |
| MS4 → MS2 (Urban Incident) | Event / message (asynchronous) | Persistent `HIGH` alert → MS2 opens an incident to investigate; MS4 keeps recording readings | Durable RabbitMQ queue, auto redelivery + dead-letter queue, idempotent consumer (`alertId`) |
| MS4 → MS3 (Smart Mobility) | Event / message (asynchronous) | Pollution peak in a zone → MS3 shows advisories / alternative routes | Durable queue, retry, eventual consistency |

- **Synchronous (REST):** immediate data, the citizen's neighborhood from MS1.
- **Asynchronous (event):** publish `PollutionAlertRaised` to notify MS2 / MS3 without blocking sensor data ingestion; no immediate response needed.

MS4 never reads another service's database, and no service reads `ecocity_db`.

## Database choice

PostgreSQL (`ecocity_db`), owned only by MS4 (database-per-service):

- relational model with foreign keys (zone → station → measurement → alert) and ACID transactions;
- SQL aggregations (`AVG`, `MAX` by zone and period) for dashboards, comparisons and reports;
- PostGIS for station locations and zone boundaries.

## Technologies

Spring Boot 4, Spring Data JPA, Hibernate Spatial; planned: Bean Validation, OpenFeign, Spring AMQP (RabbitMQ), Eureka client,
PostgreSQL + PostGIS, Angular (EcoCity pages), Docker.

## Presentation slides

- `Presentation/ms4-overview.webp`: microservice overview
- `Presentation/ms4-workflow.webp`: workflow and roles
- `Presentation/ms4-api-database.webp`: entities, REST API and database choice
- `Presentation/ms4-interactions.webp`: interactions between microservices
- `Presentation/ms4-class-diagram.webp`: UML class diagram
