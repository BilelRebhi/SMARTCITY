# ReLink Lost & Found API

MS7 ReLink service using FastAPI and MongoDB. The current match suggestions use a small,
explainable text/location heuristic; no AI model or image analysis is included yet.

## Run locally

1. Start MongoDB on `localhost:27017` and Eureka on `localhost:8761`, or leave
   `EUREKA_URL` empty in `.env` for a standalone run.
2. From this directory, install dependencies and start the API:

   ```powershell
   python -m venv .venv
   .\.venv\Scripts\Activate.ps1
   python -m pip install -r requirements-dev.txt
   uvicorn app.main:app --reload --port 8090
   ```

3. Open Swagger UI at `http://localhost:8090/docs`.

Set environment variables from `.env.example` for Eureka, MongoDB, MS1, MS3, and RabbitMQ.
When Eureka is configured, the service registers as `relink-service` and renews its lease;
the shared API Gateway exposes it under `/api/relink/**` and rewrites requests to the matching
service endpoint. This prefix keeps ReLink notifications separate from the Urban Incident
service's `/api/notifications` route. MS1 and MS3 are resolved through Eureka unless an explicit
base URL is configured; MS1 requests forward the caller's bearer token. MS3 place lookups use
`GET /api/places/{id}` and fall back to a manually supplied location if the service is unavailable.

To run MongoDB, RabbitMQ, and ReLink in Docker, start Eureka first, copy `.env.example` to
`.env`, then set `EUREKA_URL=http://host.docker.internal:8761` and
`EUREKA_INSTANCE_HOST=host.docker.internal`. Run:

```powershell
docker compose up --build
```

MongoDB data is kept in a named volume. The service container waits for MongoDB and RabbitMQ
health checks before starting.

## API flow

Create lost/found reports at `/api/reports`. Compatible reports can create deterministic,
non-AI suggestions available at `/api/matches`. Confirm a suggestion, schedule a return through
`/api/returns`, then mark it `COMPLETED` to close both reports. Notifications are stored per
citizen and can be marked read.

When RabbitMQ is configured, the service publishes `relink.match.suggested`,
`relink.match.confirmed`, `relink.match.rejected`, and `relink.return.confirmed` events to the
`relink.events` topic exchange. Publishing is best-effort; delivery retries and an outbox are
not implemented.

Authentication/authorization and image upload/storage are not included in this shared starter;
do not expose it publicly until the team adds and verifies the agreed security setup.

Run the automated tests with:

```powershell
python -m pytest
```
