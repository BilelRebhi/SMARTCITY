# Urban Incident — Angular frontend (Smart City MS2)

Angular feature of the CampusVerse app, mounted at **`/urban-incident`**
(see `src/app/app.routes.ts` + the “Urban Incident” link in the topbar and the home tile).

**One dashboard per actor, each with its own sidebar** — the sidebar menu is driven by the
route `data` of each role section (`urban-incident.routes.ts` → `components/role-layout`):

| Role dashboard | URL | Sidebar functionalities |
|---|---|---|
| Citizen | `/urban-incident/citizen/dashboard` | Dashboard · **Report Incident** · My Reports & Tracking (per-incident tracking + resolution verification) |
| Municipality Agent | `/urban-incident/agent/dashboard` | Dashboard · Review Queue → Review & Validate (accept/reject, category, priority Low→Critical) |
| Municipality Responsible (Admin) | `/urban-incident/admin/dashboard` | Dashboard · Organize Intervention (work order + assign technician + schedule) · Work Orders board · Technicians |
| Technician | `/urban-incident/technician/dashboard` | Dashboard · My Work Orders → Intervention (start, progress ring, result + “after” photos) |

Entry page `/urban-incident` lets you pick the actor workspace (“How the workflow moves”).

## Run

```bash
# 1) Backend (H2 + Swagger) — from the repo root, branch urban_incident_sarah
cd Backend/urban-incident && .\mvnw.cmd spring-boot:run      # http://localhost:8082

# 2) Frontend (this app, branch main)
cd Frontend/campusverse-web
npm install   # once
npm start     # http://localhost:4200/urban-incident
```

API calls use relative paths (`/api/incidents`, `/api/work-orders`, …) proxied to
`http://localhost:8082` by `proxy.conf.json` (same convention as Events/Municipal).
Uploaded photos are served by the backend at `/api/media/{filename}`.

## Structure (team convention)

```
features/urban-incident/
  urban-incident.routes.ts          routes + per-role sidebar data
  models/urban-incident.model.ts    DTO-aligned interfaces & constants
  services/urban-incident.service.ts  HttpClient service (all MS2 endpoints)
  shared/urban-shared.css           chips, buttons, progress, priority selector…
  components/
    role-layout/                    THE sidebar dashboard shell (one per actor)
    ui-icon/                        inline SVG icons
    mini-map/                       stylised city map (pins / click-to-pin)
  pages/
    home/                           role picker landing
    citizen/  citizen-dashboard · citizen-report · citizen-my-reports · citizen-track
    agent/    agent-dashboard · agent-queue · agent-review
    admin/    admin-dashboard · admin-organize · admin-work-orders · admin-technicians
    technician/ technician-dashboard · technician-work-orders · technician-intervention
```

Demo identity until Keycloak login is wired: citizen `1` (Youssef Citizen),
technician selectable on the technician pages.
