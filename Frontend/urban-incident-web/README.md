# Urban Pulse — Urban Incident Frontend (Smart City)

Creative, zero-build frontend for the **urban-incident** microservice, aligned with the
presentation theme *“04 / Workflow & Roles — How the workflow moves”* (sky-blue Smart City palette,
rounded cards, navy/teal gradient, skyline footer).

> This folder lives **only on the `main` branch** — the microservice branch (`urban_incident_sarah`)
> intentionally contains no frontend.

## Run it

1. Start the backend (H2 + Swagger):
   ```bash
   cd Backend/urban-incident
   .\mvnw.cmd spring-boot:run        # http://localhost:8082
   ```
2. Serve this folder with any static server, for example:
   ```bash
   cd Frontend/urban-incident-web
   npx serve .                        # or: node -e … / VS Code Live Server / python -m http.server
   ```
   …then open the printed URL (the page calls the API directly at `http://localhost:8082`, CORS is enabled).
   Simply opening `index.html` from disk also works (no build step, no dependencies).

If the backend is offline, the app automatically switches to a **demo dataset** (badge “DEMO MODE”)
mirroring the backend seeder, so the presentation never breaks.

## What you can do in the UI (one view per actor)

- **Actor cards** (from the slide) — click to switch role: Citizen → Agent → Admin → Technician.
- **Citizen** — report form: title, category, address, description, photo URLs, photo uploads,
  and **click the City Live Map to pin the location**; below, “My reports” with live status,
  progress bars and the resolution-verification buttons.
- **Municipality Agent** — review queue; Accept/Reject toggle, category & severity selects,
  animated **Low → Critical** priority selector, rejection reason when refusing.
- **Municipality Responsible (Admin)** — accepted-incident queue, work-order creation form
  (title, date, time, duration), technician picker with availability avatars, work-order board
  with inline assign/schedule actions.
- **Technician** — “Who are you?” picker, my work orders, start intervention, animated
  **progress ring + slider**, work description, final result + “after” photos to complete the repair.
- **City Live Map** — stylized animated map (moving route, pulsing pins coloured by status);
  click any pin to open the incident drawer.
- **Incident drawer** — full details, photos, 6-step status stepper, per-actor timeline
  (Citizen → Agent → Responsible → Technician → Resolution) and, when `RESOLVED`, the citizen
  verification box. Notifications bell (top-right) shows a message at every workflow step.

## Animated Smart City atmosphere

Drifting clouds, pulsing sun, twinkling skyline windows, radio signal rings, a service truck
driving endlessly along the bottom road, bouncing pins with pulse rings, count-up dashboard
counters, staggered card entrances and toast confirmations — all plain CSS/JS, no dependencies.
