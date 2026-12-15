# Urban Incident ÔÇö Angular frontend (Smart City MS2)

Angular feature of the CampusVerse app, mounted at **`/urban-incident`**
(see `src/app/app.routes.ts` + the ÔÇ£Urban IncidentÔÇØ link in the topbar and the home tile).

**One dashboard per actor, each with its own sidebar** ÔÇö the sidebar menu is driven by the
route `data` of each role section (`urban-incident.routes.ts` ÔåÆ `components/role-layout`):

| Role dashboard | URL | Sidebar functionalities |
|---|---|---|
| Citizen | `/urban-incident/citizen/dashboard` | Dashboard ┬À **Report Incident** ┬À My Reports & Tracking (per-incident tracking + resolution verification) |
| Municipality Agent | `/urban-incident/agent/dashboard` | Dashboard ┬À Review Queue ÔåÆ Review & Validate (accept/reject, category, priority LowÔåÆCritical) |
| Municipality Responsible (Admin) | `/urban-incident/admin/dashboard` | Dashboard ┬À Organize Intervention (work order + assign technician + schedule) ┬À Work Orders board ┬À Technicians |
| Technician | `/urban-incident/technician/dashboard` | Dashboard ┬À My Work Orders ÔåÆ Intervention (start, progress ring, result + ÔÇ£afterÔÇØ photos) |

Entry page `/urban-incident` lets you pick the actor workspace (ÔÇ£How the workflow movesÔÇØ).

## Run

```bash
# 1) Backend (H2 + Swagger) ÔÇö from the repo root, branch urban_incident_sarah
cd Backend/urban-incident && .\mvnw.cmd spring-boot:run      # http://localhost:8082

# 2) Frontend (this app, branch main)
cd Frontend/campusverse-web
npm install   # once
npm start     # http://localhost:4200/urban-incident
```

API calls use relative paths (`/api/incidents`, `/api/work-orders`, ÔÇª) proxied to
`http://localhost:8082` by `proxy.conf.json` (same convention as Events/Municipal).
Uploaded photos are served by the backend at `/api/media/{filename}`.

## Structure (team convention)

```
features/urban-incident/
  urban-incident.routes.ts          routes + per-role sidebar data
  models/urban-incident.model.ts    DTO-aligned interfaces & constants
  services/urban-incident.service.ts  HttpClient service (all MS2 endpoints)
  shared/urban-shared.css           chips, buttons, progress, priority selectorÔÇª
  components/
    role-layout/                    THE sidebar dashboard shell (one per actor)
    ui-icon/                        inline SVG icons
    mini-map/                       stylised city map (pins / click-to-pin)
  pages/
    home/                           role picker landing
    citizen/  citizen-dashboard ┬À citizen-report ┬À citizen-my-reports ┬À citizen-track
    agent/    agent-dashboard ┬À agent-queue ┬À agent-review
    admin/    admin-dashboard ┬À admin-organize ┬À admin-work-orders ┬À admin-technicians
    technician/ technician-dashboard ┬À technician-work-orders ┬À technician-intervention
```

Demo identity until Keycloak login is wired: citizen `1` (Youssef Citizen),
technician selectable on the technician pages.