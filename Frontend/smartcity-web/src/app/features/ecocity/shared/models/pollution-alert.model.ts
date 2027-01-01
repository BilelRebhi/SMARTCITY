import { AlertSeverity, AlertStatus, Indicator, ThresholdDirection } from './enums.model';

export interface PollutionAlert {
  id?: number;
  indicator: Indicator;
  value: number;
  /** Limit breached when the alert was raised. */
  thresholdValue: number;
  /** ABOVE or BELOW, as set on the threshold when the alert was raised. */
  thresholdDirection?: ThresholdDirection;
  severity: AlertSeverity;
  status: AlertStatus;
  triggeredAt?: string;
  measurementId: number;
  thresholdId: number;
  stationId: number;
  zoneId: number;
}
