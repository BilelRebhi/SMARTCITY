# MS4: EcoCity environmental monitoring

**Owner:** Isra Zguir
**Service:** `ecocity-service`
**Backend:** `Backend/ecocity-service`
**Port:** `8084`
**Database:** PostgreSQL database `ecocity_db` (PostGIS geometry support is used for zone boundaries when configured)

## Implemented scope

EcoCity provides CRUD APIs for zones, monitoring stations, readings, thresholds, pollution alerts, and environmental reports. It stores this data in its own database. It registers with Eureka and can be reached through the API Gateway. Swagger UI is configured by the service.

The service accepts manually submitted readings. When an active threshold exists and the reading exceeds it, EcoCity creates an alert automatically and publishes a RabbitMQ event. It keeps at most one open alert per station and indicator. Alert status can move from `OPEN` to `ACKNOWLEDGED` and `RESOLVED` (or directly from `OPEN` to `RESOLVED`).

Environmental reports calculate the average and maximum of valid readings for one zone, one indicator, and an inclusive date period. Readings are entered manually through the API; the service does not schedule simulated or physical sensor readings.

EcoCity validates Keycloak JWTs. `CITIZEN` can read city APIs; `ENVIRONMENTAL_OPERATOR`, `MUNICIPAL_ADMIN`, and `SYSTEM_ADMIN` can perform write operations; deletes and metrics are restricted to `MUNICIPAL_ADMIN` or `SYSTEM_ADMIN` as configured. The citizen-specific zone-conditions endpoint is currently restricted to environmental staff/admin roles because the project has not yet defined a trusted JWT-to-citizen-ID claim mapping.

## Actors and data model

| Actor | Current use |
|---|---|
| Municipal administrator | Manages zones, stations, and thresholds through the APIs |
| Environmental operator | Reviews readings and alerts, changes alert status, and manages report records |
| Citizen application | Can request conditions for a citizen's zone through the MS1 lookup endpoint |

The main data relationships are `Zone` to `MonitoringStation`, `MonitoringStation` to `Measurement` (the API calls it a reading), and `Measurement` plus `Threshold` to `PollutionAlert`. `EnvReport` stores calculated average and maximum values for a zone, indicator, and period. Supported indicators are `PM2_5`, `PM10`, `NO2`, `CO2`, and `NOISE_DB`.

## REST API

Call the Gateway at `http://localhost:8087` when it is running, or the service directly at `http://localhost:8084`.

| Resource | Methods and paths | Purpose |
|---|---|---|
| Zones | `GET/POST /api/zones`, `GET/PUT/DELETE /api/zones/{id}` | Manage neighborhoods |
| Citizen zone conditions | `GET /api/zones/my-zone/conditions` | Use `X-Citizen-Id`; synchronously looks up the citizen in MS1 |
| Stations | `GET/POST /api/monitoring-stations`, `GET/PUT/DELETE /api/monitoring-stations/{id}`, `PATCH /api/monitoring-stations/{id}/status` | Manage stations; list can filter by `zoneId` |
| Readings | `GET/POST /api/readings`, `GET/PUT/DELETE /api/readings/{id}` | Record and query readings; list can filter by station, indicator, and time |
| Thresholds | `GET/POST /api/thresholds`, `GET/PUT/DELETE /api/thresholds/{id}` | Configure allowed values |
| Alerts | `GET/POST /api/pollution-alerts`, `GET/DELETE /api/pollution-alerts/{id}`, `PATCH /api/pollution-alerts/{id}/status` | Create a qualifying alert and manage its status |
| Reports | `GET/POST /api/environmental-reports`, `GET/PUT/DELETE /api/environmental-reports/{id}` | Calculate and query reports by zone, indicator, and period; list can filter by zone, indicator, and period |

The controllers return `201 Created` for successful creates, `200 OK` for reads and updates, and `204 No Content` for successful deletes. Validation errors return `400`; missing records return `404`; business rule conflicts or invalid state changes return `409`; an unavailable MS1 lookup returns `503`. Protected API requests require `Authorization: Bearer <Keycloak access token>`. The zone conditions endpoint also requires `X-Citizen-Id`, and remains staff/admin-only until that ID can be bound to the authenticated citizen.

Swagger UI is available at `http://localhost:8084/swagger-ui.html` when the service is running (or through the Gateway if its route forwards that path).

## Service interactions

| Direction | Mode | Behavior and failure handling |
|---|---|---|
| MS4 to MS1 (`citizen-service`) | Synchronous OpenFeign call, resolved through Eureka | `GET /api/zones/my-zone/conditions` looks up a citizen. An MS1 404 remains a 404; other Feign failures become 503. Other EcoCity endpoints do not depend on this call. |
| MS4 to RabbitMQ | Asynchronous event publish | Creating an alert publishes `PollutionAlertRaised`; resolving one publishes `PollutionAlertResolved` to the `ecocity.events` topic exchange. The publisher logs and absorbs publish exceptions, so the REST operation can still succeed without a confirmed event. There is no outbox or retry guarantee. |
| API Gateway to MS4 | Synchronous HTTP routing | Gateway routes the EcoCity API paths to `lb://ecocity-service`, using Eureka service discovery. |

MS4 owns `ecocity_db`; it accesses another service through its API rather than reading that service's database. The RabbitMQ events describe the alert lifecycle for interested consumers. Their presence does not mean the other services have active consumers configured.

## Manual reading and alert workflow

1. Create a zone with `POST /api/zones`.
2. Create a station in that zone with `POST /api/monitoring-stations`.
3. Create an active threshold for an indicator with `POST /api/thresholds`.
4. Submit a reading for the station with `POST /api/readings`. When its value exceeds the active threshold, EcoCity creates the alert and publishes the raised event in the same service workflow.
5. List alerts with `GET /api/pollution-alerts`, then change an alert's status using `PATCH /api/pollution-alerts/{id}/status`. Resolving it publishes the resolved event.

The service skips creating another alert while that station already has an open alert for the same indicator. The explicit alert endpoint also validates that the reading exceeds a matching threshold.

## Database and deployment notes

PostgreSQL gives EcoCity relational persistence and transactional updates. The entities model zone/station/reading/alert relationships. `boundary` supports a geographic polygon representation. The service-local Compose setup starts EcoCity and PostGIS/PostgreSQL; Eureka, RabbitMQ, Keycloak, and (for the citizen-specific conditions endpoint) MS1 remain shared external services. Configure the Keycloak issuer and JWK endpoint with `KEYCLOAK_ISSUER_URI` and `KEYCLOAK_JWK_SET_URI`.

## Presentation materials

- `Documentation/Presentation/ms4-overview.svg`
- `Documentation/Presentation/ms4-workflow.svg`
- `Documentation/Presentation/ms4-interactions.svg`
- `Documentation/Presentation/ms4-api-database.svg`

## Demo requests

Open `Backend/ecocity-service/ecocity-demo.http` in IntelliJ and send the requests in order. It creates sample data in the configured database.
