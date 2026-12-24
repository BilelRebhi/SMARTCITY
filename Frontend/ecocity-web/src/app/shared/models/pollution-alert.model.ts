import { AlertSeverity, AlertStatus, Indicator } from './enums.model';

export interface PollutionAlert {
  id?: number;
  indicator: Indicator;
  value: number;
  thresholdValue: number;
  severity: AlertSeverity;
  status: AlertStatus;
  triggeredAt?: string;
  measurementId: number;
  thresholdId: number;
  stationId: number;
  zoneId: number;
}
