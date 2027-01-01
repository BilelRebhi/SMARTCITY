import { Indicator } from './enums.model';
import { Measurement } from './measurement.model';

export interface Zone {
  id?: number;
  name: string;
  district?: string | null;
  /** Zone boundary as WKT (PostGIS polygon on the backend). */
  boundary?: string;
}

/** GET /zones/my-zone/conditions: the citizen's zone, found through MS1 (Citizen). */
export interface ZoneConditions {
  zoneId: number;
  zoneName: string;
  latestReadings: (Measurement & { stationCode?: string })[];
  openAlerts: number;
}

/** One row of GET /zones/compare. Values are null when the zone has no valid reading in the period. */
export interface ZoneStatistics {
  zoneId: number;
  zoneName: string;
  average: number | null;
  max: number | null;
  latest: number | null;
  readingCount: number;
  openAlerts: number;
}

export interface ZoneComparison {
  indicator: Indicator;
  unit: string;
  from: string;
  to: string;
  zones: ZoneStatistics[];
}
