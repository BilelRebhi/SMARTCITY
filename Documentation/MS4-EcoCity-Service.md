# MS4 — EcoCity & Environmental Monitoring

**Service:** `ecocity-service`
**Database:** PostgreSQL + PostGIS (`ecocity_db`, owned by EcoCity)
**Local service port:** `8083`
**Docker Compose service port:** `8084`
**Readings:** entered manually; physical sensor integration is not part of this demo.

## What is implemented

- Zones and virtual monitoring stations.
- Manual air-quality/noise readings, indicator thresholds, and pollution alerts.
- Alert acknowledgement/resolution and environmental reports.
- REST API with validation, JSON responses, OpenAPI/Swagger, and persistence in EcoCity's own database.
- Keycloak JWT validation with the integrated realm roles `ADMIN`, `CITIZEN`, `MUNICIPAL_AGENT`, and `TECHNICIAN`.
- Eureka registration as `ecocity-service`; the Gateway routes `/api/ecocity/**` to the service.
- Actuator health, info, and metrics endpoints with role restrictions.
- Dockerfile and a service-level Compose file for EcoCity plus PostgreSQL/PostGIS.
- Optional virtual sensor simulation that records threshold-based readings for active stations.

## Main API resources

The Gateway accepts `/api/ecocity/{resource}` and forwards it to EcoCity as `/api/{resource}`.
When calling EcoCity directly, use the service routes beginning with `/api`.

| Resource | Routes |
|---|---|
| Zones | `GET/POST /api/zones`, `GET/PUT/DELETE /api/zones/{id}` |
| Stations | `GET/POST /api/monitoring-stations`, `GET/PUT/PATCH/DELETE /api/monitoring-stations/{id}` |
| Thresholds | `GET/POST /api/thresholds`, `GET/PUT/DELETE /api/thresholds/{id}` |
| Readings | `GET/POST /api/readings`, `GET/PUT/DELETE /api/readings/{id}` |
| Alerts | `GET/POST /api/pollution-alerts`, `GET/PATCH/DELETE /api/pollution-alerts/{id}` |
| Reports | `GET/POST /api/environmental-reports`, `GET/PUT/DELETE /api/environmental-reports/{id}` |
| Citizen zone | `GET /api/zones/my-zone/conditions` with `X-Citizen-Id` |

Use the checked-in [`ecocity-demo.http`](../Backend/ecocity-service/ecocity-demo.http) requests
to create a zone, station, threshold, reading, and resulting alert. They require a valid
Keycloak access token; use `ADMIN` or `MUNICIPAL_AGENT` for the write operations.

## Authentication and authorization

The Angular client obtains a Keycloak token using OIDC Authorization Code + PKCE.
The Gateway validates the JWT, and EcoCity independently validates it as a resource server.
EcoCity allows city roles to read; only `ADMIN` and `MUNICIPAL_AGENT` can write; only
`ADMIN` can delete. `GET /api/zones/my-zone/conditions` is available to citizens and
environmental staff. Its MS1 request forwards the caller's bearer token, and MS1 scopes
the requested profile to the JWT subject; the supplied citizen ID alone is not authorization.

Actuator health is public for local health checks; info is restricted to environmental staff
and metrics to admins. Health details should be restricted before a public production deployment.

## Synchronous service communication: OpenFeign + Eureka

`CitizenClient` calls MS1 using the logical service name `citizenPart`, not a fixed host/port.
The synchronous caller waits for the HTTP response. EcoCity relays the authenticated caller's
JWT so MS1 can validate the user and return only that user's profile.

The call depends on Eureka, MS1 being registered and reachable, and a token accepted by MS1.
The unit tests cover token forwarding; the complete live Keycloak -> Gateway -> EcoCity ->
Eureka -> MS1 flow still needs an environment-level test.

## Asynchronous communication: RabbitMQ

EcoCity publishes JSON alert events to the `ecocity.events` topic exchange with routing keys
`ecocity.alert.raised` and `ecocity.alert.resolved`. Publication is best-effort: if RabbitMQ is
unavailable, EcoCity logs a warning and continues. There is no outbox or application-level
retry. A matching consumer in MS2/MS3 is not part of the EcoCity service and must be connected
and tested with the owning service team before claiming an end-to-end event flow.

## Docker and local ports

Run `docker compose up --build` from `Backend/ecocity-service` to start the EcoCity service
and its PostGIS database. The default host ports are `8084` for EcoCity and `5433` for
PostgreSQL. Eureka, the Gateway, and Keycloak remain external. Running the service directly
with Maven uses port `8083` and the local database defaults from `application.properties`.
There is no full-stack Compose file at the repository root yet.

## Frontend and verification status

The integrated Angular EcoCity page displays zones, stations, and open alerts; it is currently
a read dashboard, not a data-entry form. It refreshes automatically and shows the latest
reading against its active threshold. Create demo records with the authenticated HTTP requests
above, then view them at `/ecocity`.

To generate simulated readings locally, create an active station and active threshold using the
demo requests, set the station's `samplingIntervalSec` to `10`, and start EcoCity with
`ECOCITY_SIMULATOR_ENABLED=true`. The simulator emits a repeating below-limit, near-limit,
above-limit sequence so the UI can demonstrate the three states. It is disabled by default;
these are synthetic demo measurements, not physical sensor data.

EcoCity's focused Maven test suite covers service behavior, alert publishing, JWT role mapping,
and security rules. Unit tests do not replace the live checks for Keycloak login, PostgreSQL,
Eureka registration, Gateway routing, Feign-to-MS1, or RabbitMQ consumers.
