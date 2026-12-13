# Urban Incident — Smart City Microservice

Citizen-reported urban incidents, handled through the full municipal workflow
from the presentation slide **“04 / Workflow & Roles — How the workflow moves”**:

| Actor | Step | What they do |
|---|---|---|
| **Citizen** | Report incident | Add description & photos, pin the location, track status |
| **Municipality Agent** | Review & validate | Check report, accept / reject, set category & priority |
| **Municipality Responsible (Admin)** | Organize intervention | Create work order, assign technician, schedule repair |
| **Technician** | Execute & update | Perform repair, update progress, record result |

**Business rules implemented**

- **One work order per task** — a second work order for the same incident returns `409 Conflict`.
- **Priority: Low → Critical** — set by the agent at review (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), inherited by the work order.
- **Status tracking** — `REPORTED → UNDER_REVIEW → ACCEPTED/REJECTED → ASSIGNED → IN_PROGRESS → RESOLVED → VERIFIED`; every step appears in `GET /api/incidents/{id}/timeline` and generates an in-app notification.
- **Resolution verification** — after the technician records the result (`RESOLVED`), the citizen verifies (`VERIFIED`) or disputes (back to `IN_PROGRESS`). Only one verification per incident.

## Stack

- Java 17 · Spring Boot 3.2.0 · Spring Cloud 2023.0.3 (Eureka client, OpenFeign, LoadBalancer)
- RabbitMQ (async notifications; the app also runs fine without a broker)
- **H2 in-memory database** (`jdbc:h2:mem:urban_incident_db`) + H2 console at `/h2-console`
- **Springdoc OpenAPI / Swagger UI** at `/swagger-ui.html`
- Keycloak OAuth2 resource server — *unchanged configuration* (`issuer-uri=http://localhost:8089/realms/SmartCityRealm`).
  For local Swagger demos only, set `app.security.enabled=false` (default in `application.properties`) to use the
  demo profile; set it to `true` to enforce Keycloak JWT + role checks (`@PreAuthorize` on every mutating endpoint).

## Run it (H2 + Swagger, no other service required)

```bash
cd Backend/urban-incident
./mvnw spring-boot:run     # Windows: .\mvnw.cmd spring-boot:run
```

- API base URL: `http://localhost:8082`
- Swagger UI: `http://localhost:8082/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8082/v3/api-docs`
- H2 console: `http://localhost:8082/h2-console` (JDBC `jdbc:h2:mem:urban_incident_db`, user `sa`, empty password)

On startup a `DataSeeder` inserts 4 technicians and 2 sample incidents so the UI/Swagger are never empty.

Optional environment toggles: `EUREKA_ENABLED=false` (default `false` for Eureka client),
`app.security.enabled=true` to turn Keycloak back on, Rabbit listener auto-startup already disabled.

## Test the whole workflow in Swagger (in this order)

1. **Citizen — report:** `POST /api/incidents`
   ```json
   { "title": "Deep pothole", "description": "Cars swerve into the bike lane",
     "category": "ROAD_DAMAGE", "latitude": 36.7992, "longitude": 10.1802,
     "address": "Av. Bourguiba, Tunis", "citizenId": 1, "citizenName": "Youssef Citizen",
     "photoUrls": ["https://example.com/pothole.jpg"] }
   ```
   → `201`, status `REPORTED`. Then optionally `POST /api/incidents/{id}/photos` (multipart, form key `files`) to upload real photos; files are served by `GET /api/media/{filename}`.
2. **Agent — review:** `GET /api/incidents/queue/agent`, then `PATCH /api/incidents/{id}/review`
   ```json
   { "decision": "ACCEPT", "category": "ROAD_DAMAGE", "priority": "HIGH", "severity": "MODERATE", "reviewedBy": "Nadia Agent" }
   ```
   → `ACCEPTED`. (`REJECT` requires `rejectionReason`.)
3. **Admin — organize:** `GET /api/incidents/queue/admin`, `GET /api/technicians`, then `POST /api/work-orders`
   ```json
   { "incidentId": 1, "title": "Repair road surface", "priority": "HIGH",
     "plannedDate": "2026-12-20", "startTime": "08:00", "estimatedDuration": 180, "technicianId": 1 }
   ```
   → `201 ASSIGNED` (repeat → `409`, one work order per incident). Without a technician: `PATCH /api/work-orders/{id}/assign?technicianId=2`; schedule anytime with `PATCH /api/work-orders/{id}/schedule`.
4. **Technician — execute:** `GET /api/work-orders/technician/{id}`, `POST /api/interventions/start?workOrderId={id}`,
   `PATCH /api/interventions/{id}/progress` `{ "progressPercent": 60, "workDescription": "Base compacted" }`,
   `PATCH /api/interventions/{id}/complete` `{ "progressPercent": 100, "result": "Surface rebuilt and reopened" }` → incident `RESOLVED`.
5. **Citizen — verify & track:** `POST /api/confirmations` `{ "incidentId": 1, "isResolved": true, "feedback": "Perfect!", "confirmedBy": "Youssef Citizen" }` → `VERIFIED`;
   `GET /api/incidents/{id}/timeline` shows every actor’s step; `GET /api/incidents/stats` feeds the dashboard.

## Main endpoints

| Method & path | Actor |
|---|---|
| `POST /api/incidents` · `POST /api/incidents/{id}/photos` · `GET /api/incidents/citizen/{citizenId}` · `GET /api/incidents/{id}/timeline` | Citizen |
| `PATCH /api/incidents/{id}/review` · `GET /api/incidents/queue/agent` | Agent |
| `POST /api/work-orders` · `PATCH /api/work-orders/{id}/assign` · `PATCH /api/work-orders/{id}/schedule` · `GET /api/incidents/queue/admin` | Admin |
| `POST /api/interventions/start` · `PATCH /api/interventions/{id}/progress` · `PATCH /api/interventions/{id}/complete` · `POST /api/interventions/{id}/photos` | Technician |
| `POST /api/confirmations` · `GET /api/confirmations/incident/{id}` | Citizen (verification) |
| `GET /api/incidents` · `GET /api/incidents/{id}` · `GET /api/incidents/stats` · `GET /api/technicians` · `GET /api/notifications/recipient/{id}` · `GET /api/media/{filename}` | All |

Automated proof: `.\mvnw.cmd test` — 3 tests, including `fullFourActorWorkflowWithBusinessRules`
(MockMvc over H2 covering the exact sequence above + the `409`/reject-reason/verify-too-early rules).

## Frontend

The creative demo frontend lives **only on the `main` branch** (never inside this microservice):
`Frontend/urban-incident-web/` — see its README.
