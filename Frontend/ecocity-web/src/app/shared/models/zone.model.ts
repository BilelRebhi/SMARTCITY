export interface Zone {
  id?: number;
  name: string;
  district: string;
  /** Zone boundary as WKT (PostGIS polygon on the backend). */
  boundary?: string;
}

/** One line of GET /api/zones/compare. */
export interface ZoneComparison {
  zoneId: number;
  zoneName: string;
  avgValue: number;
  maxValue: number;
}
