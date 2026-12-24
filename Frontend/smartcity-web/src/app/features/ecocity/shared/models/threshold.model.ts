import { AlertSeverity, Indicator } from './enums.model';

export interface Threshold {
  id?: number;
  indicator: Indicator;
  maxValue: number;
  unit: string;
  severity: AlertSeverity;
  active: boolean;
}
