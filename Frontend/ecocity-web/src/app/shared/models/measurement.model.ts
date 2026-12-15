import { Indicator, MeasurementQuality } from './enums.model';

export interface Measurement {
  id?: number;
  indicator: Indicator;
  value: number;
  unit: string;
  recordedAt?: string;
  quality?: MeasurementQuality;
  stationId: number;
}
