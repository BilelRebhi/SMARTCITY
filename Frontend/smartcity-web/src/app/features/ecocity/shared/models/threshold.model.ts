import { AlertSeverity, Indicator, ThresholdDirection } from './enums.model';

export interface Threshold {
  id?: number;
  indicator: Indicator;
  maxValue: number;
  unit: string;
  severity: AlertSeverity;
  direction: ThresholdDirection;
  active: boolean;
}
