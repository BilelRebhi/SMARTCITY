# ReLink Lost & Found API

Initial MS7 backend using FastAPI and MongoDB. The current match suggestions use a small,
explainable text/location heuristic; no AI model or image analysis is included yet.

## Run locally

1. Start MongoDB on `localhost:27017`.
2. From this directory, install dependencies and start the API:

   ```powershell
   python -m venv .venv
   .\.venv\Scripts\Activate.ps1
   python -m pip install -r requirements-dev.txt
   uvicorn app.main:app --reload --port 8089
   ```

3. Open Swagger UI at `http://localhost:8089/docs`.

Set environment variables from `.env.example` when using non-default MongoDB, MS1, MS3, or
RabbitMQ locations. External calls are optional in a local standalone run. MS1 requests forward
the caller's bearer token; MS3 place lookups use `GET /api/places/{id}` and fall back to a
manually supplied location if the service is unavailable.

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
