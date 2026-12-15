# microservice/ — Urban Incident frontend (main branch only)

This folder — **`Frontend/campusverse-web/microservice/`**, on the **`main` branch only** —
contains Sarah’s **Urban Incident frontend files**:

```
Frontend/campusverse-web/microservice/
└── urban-incident-frontend/     ← copy of the Angular feature
    ├── models/                  DTO-aligned interfaces & constants
    ├── services/                per-role API services (citizen / agent / admin / technician),
    │                            auth (Keycloak-style demo roles), push (Web Push)
    ├── guards/                  role guard (one workspace per Keycloak role)
    ├── interceptors/            Bearer-token interceptor (demo token -> real Keycloak JWT later)
    ├── components/              role-layout (sidebar shell per actor), mini-map (Leaflet/OSM), ui-icon
    ├── shared/                  feature styles (chips, buttons, SLA, stepper, timeline…)
    └── pages/
        ├── home/                entry redirector
        ├── login/               Keycloak-style sign-in (demo accounts per role)
        ├── city-map/            public City Pulse map
        ├── citizen/             dashboard · report wizard (photo/location/details, QR phone upload,
        │                        danger button, voice) · my-reports · track/verify (before/after slider)
        ├── agent/               dashboard (backlog + SLA) · review queue (danger first) · review & validate (photo triage)
        ├── admin/               dashboard (delays/hotspots) · organize (best technician, grouping)
        │                        work-orders board (assign/schedule/honest delay) · technicians (duty status)
        └── technician/          dashboard (today’s route) · my work orders · mobile-first intervention steps
```

## Important — how to run it

The **runnable Angular application** is this same app — **`Frontend/campusverse-web`** on the
`main` branch: the feature above is integrated at
`src/app/features/urban-incident/` (identical code), routed at `/urban-incident` with a sidebar
dashboard per actor. This `microservice/` folder (kept at the app root, outside `src/`, so it
does not affect the build) is the dedicated copy of Sarah’s frontend files for the Urban
Incident microservice.

```powershell
# 1) Backend — branch urban_incident_sarah, folder Backend/urban-incident (port 8082, H2, Swagger)
cd Backend\urban-incident
.\mvnw.cmd spring-boot:run

# 2) Frontend — this branch (main)
cd Frontend\campusverse-web
npm install   # once
npm start     # http://localhost:4200/urban-incident
```

> Frontend files live **only on `main`** — the `urban_incident_sarah` branch contains only the
> backend microservice (`Backend/urban-incident`), by design.
