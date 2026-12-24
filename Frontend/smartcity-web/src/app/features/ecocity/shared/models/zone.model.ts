export interface Zone {
  id?: number;
  name: string;
  district: string;
  /** Zone boundary as WKT (PostGIS polygon on the backend). */
  boundary?: string;
}
