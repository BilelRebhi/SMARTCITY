# Smart City — Web Platform for Urban Management and Municipal Services

AWD mini-project (Distributed Web Architecture) — ESPRIT, academic year 2026/2027.

Smart City gives residents one website to report street problems, follow municipal requests,
book public facilities, check traffic and environmental conditions, take part in local
consultations and recover lost items. Municipal staff use it to review reports, assign repairs
and follow every request until a decision is made.

## Actors

| Actor | Main role |
|---|---|
| Citizen | Manages a profile, reports incidents, books facilities, follows requests and events |
| Municipal administrator | Configures services and rules, assigns resources, reviews dashboards |
| Municipal agent | Validates reports and administrative requests, sets priorities, verifies repairs |
| Technician | Carries out field repairs and updates intervention progress |

## Services & Infrastructure

| # | Component | Folder | Eureka Name | Port | Tech / Java | Database | JWT Auth | Owner |
|---|---|---|---|---|---|---|---|---|
| — | Eureka Discovery Server | `Backend/Eureka` | — | `8761` | Spring Boot `4.0.10` / Java 17 | — | No | Team |
| — | API Gateway | `Backend/api-gateway` | `api-gateway` | `8087` | Spring Boot `4.2.0` / Java 17 | — | Yes (`smart-city`) | Team |
| MS1 | Citizen & Civic Participation | `Backend/citizen participation_userMod/citizenPart` | `citizenPart` | `8081` | Spring Boot `4.1.2` / Java 17 | PostgreSQL (`citizen_participation_db`) | Yes (`smart-city`) | TBD |
| MS2 | Urban Incident & Maintenance | `Backend/urban-incident` | `urban-incident` | `8082` | Spring Boot `3.2.0` / Java 17 | H2 in-memory | Yes (`smart-city`) | Sarra Guesmi |
| MS3 | Smart Mobility & Traffic | `Backend/smart-mobility-service` | `smart-mobility-service` | `8088` | Spring Boot `4.1.2` / Java 17 | H2 (`dev` default) / PostgreSQL (`smart_mobility_db`) | Via Gateway | TBD |
| MS4 | [EcoCity & Environmental Monitoring](Documentation/MS4-EcoCity-Service.md) | `Backend/ecocity-service` | `ecocity-service` | `8083` | Spring Boot `4.2.0` / Java 21 | PostgreSQL + PostGIS (`ecocity_db`) | Yes (`smart-city`) | Isra Zguir |
| MS5 | Digital Municipal Services | `Backend/new-backend` | `municipal-service` | `8085` | Spring Boot `3.2.5` / Java 21 | MySQL (`municipal_db`) | Via Gateway | Bilel Rebhi |
| MS6 | Smart Places & Public Facilities | `Backend/smart-places-service` | `smart-places-service` | `8086` | Spring Boot `4.1.2` / Java 17 | MySQL (`smart_places_db`) | Via Gateway | TBD |
| MS7 | ReLink — Lost & Found | `Backend/ai-service` | `relink-service` | `8090` | Python / FastAPI | MongoDB (`relink_ai`) | Via Gateway | Team |
| — | Events (legacy CampusVerse module) | `Backend/event-service` | `event-service` | `8084` | Spring Boot `4.1.2` / Java 21 | PostgreSQL (`events_db`) | Via Gateway | TBD |
| — | Web Frontend | `Frontend/smartcity-web` | — | `4200` | Angular `21.2` | — | Keycloak PKCE (`smartcity-web`) | Team |

## Architecture

- **Frontend:** single Angular application (`Frontend/smartcity-web`), proxying `/api/**` to `http://localhost:8087`.
- **API Gateway:** single entry point (`8087`), JWT validation and routing via Eureka.
- **Eureka Discovery Server:** service registration and discovery (`8761`).
- **Keycloak:** OAuth2 / OIDC authentication (`8089`, realm `smart-city`) — see [KEYCLOAK_CONFIGURATION_GUIDE.md](KEYCLOAK_CONFIGURATION_GUIDE.md) and export [smart-city-realm.json](Backend/api-gateway/keycloak/smart-city-realm.json).
- **Realm roles:** `ADMIN`, `CITIZEN`, `MUNICIPAL_AGENT`, `TECHNICIAN`.
- **Synchronous communication:** REST / OpenFeign.
- **Asynchronous communication:** RabbitMQ (`5672`).
- **Databases:** database-per-service (PostgreSQL `5432`, MySQL `3306`/`3307`, MongoDB `27017`, H2 in-memory for local dev in MS2/MS3).
- **Config Server / global Docker Compose:** planned (not yet present at repository root).

## Startup Order

1. **Keycloak (`8089`)** — start Keycloak and import `Backend/api-gateway/keycloak/smart-city-realm.json` (see [KEYCLOAK_CONFIGURATION_GUIDE.md](KEYCLOAK_CONFIGURATION_GUIDE.md)).
2. **Databases & Broker** — start PostgreSQL (`5432`), MySQL (`3306` or set `DB_PORT`), MongoDB (`27017` for MS7), and RabbitMQ (`5672`, optional for basic startup).
3. **Eureka (`8761`)** — `cd Backend/Eureka && mvnw spring-boot:run`
4. **API Gateway (`8087`)** — `cd Backend/api-gateway && mvnw spring-boot:run`
5. **Microservices** — start the needed services (`urban-incident` and `smart-mobility-service` run in-memory with H2 without external DB). Confirm they register on `http://localhost:8761`.
6. **Frontend (`4200`)** — `cd Frontend/smartcity-web && npm install && npm start`

## Repository structure

```
Backend/                    one project per microservice + Eureka + API Gateway
Frontend/smartcity-web/     Angular website; each microservice has its pages in src/app/features/<name>/
Documentation/Presentation/ validation slides
Documentation/Diagrams/     global architecture, use case and class diagrams
KEYCLOAK_CONFIGURATION_GUIDE.md
README.md
```

## Team

| Member | Microservice |
|---|---|
| Isra Zguir | MS4 — EcoCity & Environmental Monitoring |
| Sarra Guesmi | MS2 — Urban Incident & Maintenance |
| Bilel Rebhi | MS5 — Digital Municipal Services |
| Nour Ammar | TBD |
| Eya Hwess | TBD |
| Eya Abdellaoui | TBD |

## How to contribute

1. Clone: `git clone https://github.com/Isra-zguir/CampusVerse.git`
2. Create your own branch: `git checkout -b feature/<your-service>`
3. Work only inside **your** folders:
   - backend: `Backend/<your-service>/`
   - frontend: `Frontend/smartcity-web/src/app/features/<your-feature>/`
   - documentation: `Documentation/` (your service file and diagrams)
4. Before pushing: `git pull origin main`
5. Push your branch and open a **Pull Request** to `main`.
