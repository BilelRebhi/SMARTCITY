import { Indicator } from './enums.model';

export interface EnvReport {
  id?: number;
  zoneId: number;
  zoneName?: string;
  indicator: Indicator;
  periodStart: string;
  periodEnd: string;
  avgValue?: number;
  maxValue?: number;
}

export interface EnvReportRequest {
  zoneId: number;
  indicator: Indicator;
  periodStart: string;
  periodEnd: string;
}
