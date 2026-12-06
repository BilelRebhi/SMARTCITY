# EcoCity - Frontend (MS4)

Angular frontend for MS4, EcoCity & Environmental Monitoring.

## Structure

```
src/
├── app/
│   ├── core/
│   │   └── services/     # one service per MS4 endpoint group
│   └── shared/
│       └── models/       # TypeScript interfaces and enums matching the MS4 entities
└── environments/
```

Pages (admin set-up, agent dashboard and alerts, citizen view) will be added under `app/features/`.

## Services

| Service | Endpoints |
|---|---|
| `MonitoringStationService` | `GET /api/stations`, `POST /api/stations`, `GET /api/stations/{id}/measurements` |
| `MeasurementService` | `POST /api/measurements` |
| `ThresholdService` | `PUT /api/thresholds/{id}` |
| `PollutionAlertService` | `PUT /api/alerts/{id}/status` |
| `ZoneService` | `GET /api/zones/compare` |
| `EnvReportService` | `POST /api/reports` |

## Development

```bash
npm install
npm start
```

Open `http://localhost:4200/`. The API URL is set in `src/environments/environment.ts`
(`http://localhost:8084/api` in development, `/api` through the API Gateway in production).
