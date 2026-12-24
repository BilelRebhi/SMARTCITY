import { StationStatus } from './enums.model';

export interface MonitoringStation {
  id?: number;
  code: string;
  name: string;
  latitude: number;
  longitude: number;
  status: StationStatus;
  samplingIntervalSec: number;
  zoneId: number;
}
