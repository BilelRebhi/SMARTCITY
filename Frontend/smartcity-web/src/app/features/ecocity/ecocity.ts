import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, forkJoin, map, merge, of, startWith, Subject, switchMap, timer } from 'rxjs';
import { ZoneService } from './core/services/zone.service';
import { MonitoringStationService } from './core/services/monitoring-station.service';
import { PollutionAlertService } from './core/services/pollution-alert.service';
import { MeasurementService } from './core/services/measurement.service';
import { ThresholdService } from './core/services/threshold.service';
import { Measurement } from './shared/models/measurement.model';

type ReadingStatus = 'good' | 'near-limit' | 'alert' | 'unconfigured' | 'check';

interface LatestReading extends Measurement {
  key: string;
  stationName: string;
  zoneName: string;
  threshold?: number;
  status: ReadingStatus;
}

const REFRESH_INTERVAL_MS = 5000;

@Component({
  selector: 'app-ecocity',
  templateUrl: './ecocity.html',
  styleUrl: './ecocity.css'
})
export class EcoCity {
  private readonly zones = inject(ZoneService);
  private readonly stations = inject(MonitoringStationService);
  private readonly alerts = inject(PollutionAlertService);
  private readonly measurements = inject(MeasurementService);
  private readonly thresholds = inject(ThresholdService);
  readonly refresh = new Subject<void>();
  readonly state = toSignal(
    merge(this.refresh, timer(0, REFRESH_INTERVAL_MS)).pipe(
      switchMap(() => forkJoin({
        zones: this.zones.getZones(),
        stations: this.stations.getStations(),
        alerts: this.alerts.getOpenAlerts(),
        readings: this.measurements.getReadings(),
        thresholds: this.thresholds.getActiveThresholds()
      }).pipe(
        map(data => {
          const zoneNames = new Map(data.zones.map(zone => [zone.id, zone.name]));
          const stationsById = new Map(data.stations.map(station => [station.id, station]));
          const thresholdsByIndicator = new Map(data.thresholds.map(threshold => [threshold.indicator, threshold]));
          const seen = new Set<string>();
          const latestReadings: LatestReading[] = [];

          for (const reading of data.readings) {
            const station = stationsById.get(reading.stationId);
            if (!station) continue;

            const key = `${reading.stationId}-${reading.indicator}`;
            if (seen.has(key)) continue;
            seen.add(key);

            const threshold = thresholdsByIndicator.get(reading.indicator);
            const status: ReadingStatus = reading.quality && reading.quality !== 'VALID'
              ? 'check'
              : !threshold
                ? 'unconfigured'
                : reading.value > threshold.maxValue
                  ? 'alert'
                  : reading.value >= threshold.maxValue * 0.8
                    ? 'near-limit'
                    : 'good';

            latestReadings.push({
              ...reading,
              key,
              stationName: station.name,
              zoneName: zoneNames.get(station.zoneId) || `Zone ${station.zoneId}`,
              threshold: threshold?.maxValue,
              status
            });
          }

          return { kind: 'ready' as const, ...data, zoneNames, latestReadings };
        }),
        catchError(error => {
          const message = error.status === 403
            ? 'Your account does not have access to EcoCity.'
            : error.status === 401
              ? 'Your session has expired. Sign in again.'
              : 'Could not load environmental data. Check the connection and try again.';
          return of({ kind: 'error' as const, message });
        })
      )),
      startWith({ kind: 'loading' as const })
    ),
    { initialValue: { kind: 'loading' as const } }
  );

  readingStatusLabel(status: ReadingStatus): string {
    switch (status) {
      case 'good': return 'Good';
      case 'near-limit': return 'Near limit';
      case 'alert': return 'Alert';
      case 'unconfigured': return 'No threshold';
      case 'check': return 'Check reading';
    }
  }
}