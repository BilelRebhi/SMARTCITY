# microservice/ ÔÇö Urban Incident frontend (main branch only)

This folder ÔÇö **`Frontend/campusverse-web/microservice/`**, on the **`main` branch only** ÔÇö
contains SarahÔÇÖs **Urban Incident frontend files**:

```
Frontend/campusverse-web/microservice/
ÔööÔöÇÔöÇ urban-incident-frontend/     ÔåÉ copy of the Angular feature
    Ôö£ÔöÇÔöÇ models/                  DTO-aligned interfaces & constants
    Ôö£ÔöÇÔöÇ services/                per-role API services (citizen / agent / admin / technician),
    Ôöé                            auth (Keycloak-style demo roles), push (Web Push)
    Ôö£ÔöÇÔöÇ guards/                  role guard (one workspace per Keycloak role)
    Ôö£ÔöÇÔöÇ interceptors/            Bearer-token interceptor (demo token -> real Keycloak JWT later)
    Ôö£ÔöÇÔöÇ components/              role-layout (sidebar shell per actor), mini-map (Leaflet/OSM), ui-icon
    Ôö£ÔöÇÔöÇ shared/                  feature styles (chips, buttons, SLA, stepper, timelineÔÇª)
    ÔööÔöÇÔöÇ pages/
        Ôö£ÔöÇÔöÇ home/                entry redirector
        Ôö£ÔöÇÔöÇ login/               Keycloak-style sign-in (demo accounts per role)
        Ôö£ÔöÇÔöÇ city-map/            public City Pulse map
        Ôö£ÔöÇÔöÇ citizen/             dashboard ┬À report wizard (photo/location/details, QR phone upload,
        Ôöé                        danger button, voice) ┬À my-reports ┬À track/verify (before/after slider)
        Ôö£ÔöÇÔöÇ agent/               dashboard (backlog + SLA) ┬À review queue (danger first) ┬À review & validate (photo triage)
        Ôö£ÔöÇÔöÇ admin/               dashboard (delays/hotspots) ┬À organize (best technician, grouping)
        Ôöé                        work-orders board (assign/schedule/honest delay) ┬À technicians (duty status)
        ÔööÔöÇÔöÇ technician/          dashboard (todayÔÇÖs route) ┬À my work orders ┬À mobile-first intervention steps
```

## Important ÔÇö how to run it

The **runnable Angular application** is this same app ÔÇö **`Frontend/campusverse-web`** on the
`main` branch: the feature above is integrated at
`src/app/features/urban-incident/` (identical code), routed at `/urban-incident` with a sidebar
dashboard per actor. This `microservice/` folder (kept at the app root, outside `src/`, so it
does not affect the build) is the dedicated copy of SarahÔÇÖs frontend files for the Urban
Incident microservice.

```powershell
# 1) Backend ÔÇö branch urban_incident_sarah, folder Backend/urban-incident (port 8082, H2, Swagger)
cd Backend\urban-incident
.\mvnw.cmd spring-boot:run

# 2) Frontend ÔÇö this branch (main)
cd Frontend\campusverse-web
npm install   # once
npm start     # http://localhost:4200/urban-incident
```

> Frontend files live **only on `main`** ÔÇö the `urban_incident_sarah` branch contains only the
> backend microservice (`Backend/urban-incident`), by design.