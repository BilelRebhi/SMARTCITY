import { ChangeDetectorRef, Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { catchError, finalize, forkJoin, map, merge, of, startWith, Subject, switchMap, timer, Observable } from 'rxjs';
import { AuthService } from '../../auth';
import { ZoneService } from './core/services/zone.service';
import { MonitoringStationService } from './core/services/monitoring-station.service';
import { PollutionAlertService } from './core/services/pollution-alert.service';
import { MeasurementService } from './core/services/measurement.service';
import { ThresholdService } from './core/services/threshold.service';
import { EnvReportService } from './core/services/env-report.service';
import { AlertSeverity, AlertStatus, Indicator, StationStatus, ThresholdDirection } from './shared/models/enums.model';
import { Measurement } from './shared/models/measurement.model';
import { PollutionAlert } from './shared/models/pollution-alert.model';
import { MonitoringStation } from './shared/models/monitoring-station.model';
import { Threshold } from './shared/models/threshold.model';
import { Zone, ZoneComparison, ZoneConditions } from './shared/models/zone.model';
import { buildHistoryView, CHART, ChartPoint, HistoryView, nearestPointIndex, toLocalDateTime } from './history-chart';

type ReadingStatus = 'good' | 'near-limit' | 'alert' | 'unconfigured' | 'check';

/** Result of a user-triggered request (my zone, zone comparison, history). */
type Lookup<T> =
  | { kind: 'idle' }
  | { kind: 'loading' }
  | { kind: 'ready'; data: T }
  | { kind: 'error'; message: string };

/** Key where the Citizen participation page stores the user's MS1 profile id. */
const CITIZEN_PROFILE_KEY_PREFIX = 'smartcity.profile.';

interface LatestReading extends Measurement {
  key: string;
  stationName: string;
  zoneName: string;
  threshold?: number;
  thresholdDirection?: ThresholdDirection;
  status: ReadingStatus;
}

const REFRESH_INTERVAL_MS = 5000;

/** Where an action's success or error message is shown. */
type MessageScope = 'management' | 'alerts' | 'reports';

function localDate(daysAgo: number): string {
  return toLocalDateTime(new Date(Date.now() - daysAgo * 86_400_000)).slice(0, 10);
}

@Component({
  selector: 'app-ecocity',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './ecocity.html',
  styleUrls: ['./ecocity.css', './ecocity-data.css']
})
export class EcoCity {
  readonly auth = inject(AuthService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private readonly zones = inject(ZoneService);
  private readonly stations = inject(MonitoringStationService);
  private readonly alerts = inject(PollutionAlertService);
  private readonly measurements = inject(MeasurementService);
  private readonly thresholds = inject(ThresholdService);
  private readonly reports = inject(EnvReportService);
  readonly chart = CHART;
  readonly indicators = Object.values(Indicator);
  readonly severities = Object.values(AlertSeverity).filter(severity => severity !== AlertSeverity.MEDIUM);
  readonly directions = Object.values(ThresholdDirection);
  readonly zoneDraft = { name: '' };
  readonly stationDraft = {
    code: '',
    name: '',
    latitude: 36.8065,
    longitude: 10.1815,
    samplingIntervalSec: 10,
    zoneId: null as number | null
  };
  stationEditDraft = {
    code: '',
    name: '',
    latitude: 36.8065,
    longitude: 10.1815,
    samplingIntervalSec: 10,
    zoneId: null as number | null
  };
  editingStationId: number | null = null;
  readonly thresholdDraft = {
    indicator: Indicator.PM10,
    maxValue: 50,
    severity: AlertSeverity.HIGH,
    direction: ThresholdDirection.ABOVE
  };
  thresholdEditDraft: {
    maxValue: number;
    severity: AlertSeverity | null;
    direction: ThresholdDirection;
  } = {
    maxValue: 50,
    severity: AlertSeverity.HIGH,
    direction: ThresholdDirection.ABOVE
  };
  editingThresholdId: number | null = null;
  readonly citizenProfileId = this.readCitizenProfileId();
  readonly myZone = signal<Lookup<ZoneConditions>>({ kind: 'idle' });
  readonly compareDraft = {
    zoneIds: [] as number[],
    indicator: Indicator.PM10,
    from: '',
    to: ''
  };
  readonly comparison = signal<Lookup<ZoneComparison>>({ kind: 'idle' });
  readonly reportDraft = {
    zoneId: null as number | null,
    indicator: Indicator.PM10,
    periodStart: localDate(6),
    periodEnd: localDate(0)
  };
  readonly historyPeriods = [
    { hours: 1, label: 'Last hour' },
    { hours: 6, label: 'Last 6 hours' },
    { hours: 24, label: 'Last 24 hours' }
  ];
  readonly historyDraft = { stationId: null as number | null, indicator: Indicator.PM10, hours: 1 };
  readonly history = signal<Lookup<HistoryView>>({ kind: 'idle' });
  readonly hoverIndex = signal<number | null>(null);
  messageScope: MessageScope = 'management';
  saving = false;
  actionMessage = '';
  actionError = '';
  readonly refresh = new Subject<void>();
  readonly state = toSignal(
    merge(this.refresh, timer(0, REFRESH_INTERVAL_MS)).pipe(
      switchMap(() => forkJoin({
        zones: this.zones.getZones(),
        stations: this.stations.getStations(),
        alerts: this.alerts.getActiveAlerts(),
        readings: this.measurements.getLatestReadings(),
        thresholds: this.thresholds.getThresholds(),
        reports: this.reports.getReports()
      }).pipe(
        map(data => {
          const zoneNames = new Map(data.zones.map(zone => [zone.id, zone.name]));
          const stationsById = new Map(data.stations.map(station => [station.id, station]));
          const thresholdsByIndicator = new Map(
            data.thresholds.filter(threshold => threshold.active).map(threshold => [threshold.indicator, threshold])
          );
          const thresholdDirections = new Map(
            data.thresholds.map(threshold => [threshold.id, threshold.direction ?? ThresholdDirection.ABOVE])
          );
          const seen = new Set<string>();
          const latestReadings: LatestReading[] = [];

          const readingsNewestFirst = [...data.readings].sort((a, b) =>
            (b.recordedAt || '').localeCompare(a.recordedAt || '')
          );
          for (const reading of readingsNewestFirst) {
            const station = stationsById.get(reading.stationId);
            if (!station || station.status !== StationStatus.ACTIVE) continue;

            const threshold = thresholdsByIndicator.get(reading.indicator);
            if (!threshold) continue;

            const key = `${reading.stationId}-${reading.indicator}`;
            if (seen.has(key)) continue;
            seen.add(key);

            const direction = threshold?.direction ?? ThresholdDirection.ABOVE;
            const breached = threshold && (direction === ThresholdDirection.BELOW
              ? reading.value < threshold.maxValue
              : reading.value > threshold.maxValue);
            const nearLimit = threshold && (direction === ThresholdDirection.BELOW
              ? reading.value <= threshold.maxValue * 1.2
              : reading.value >= threshold.maxValue * 0.8);
            const status: ReadingStatus = reading.quality && reading.quality !== 'VALID'
              ? 'check'
              : !threshold
                ? 'unconfigured'
                : breached
                  ? 'alert'
                  : nearLimit
                    ? 'near-limit'
                    : 'good';

            latestReadings.push({
              ...reading,
              key,
              stationName: station.name,
              zoneName: zoneNames.get(station.zoneId) || `Zone ${station.zoneId}`,
              threshold: threshold?.maxValue,
              thresholdDirection: threshold?.direction ?? ThresholdDirection.ABOVE,
              status
            });
          }

          return { kind: 'ready' as const, ...data, zoneNames, thresholdDirections, latestReadings };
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

  constructor() {
    if (this.citizenProfileId !== null) this.loadMyZone();
  }

  /** Air and noise in the user's neighborhood: MS4 gets the neighborhood from MS1 with OpenFeign. */
  loadMyZone(): void {
    if (this.citizenProfileId === null) return;
    this.myZone.set({ kind: 'loading' });
    this.zones.getMyZoneConditions(this.citizenProfileId).subscribe({
      next: data => this.myZone.set({ kind: 'ready', data }),
      error: (error: unknown) => this.myZone.set({ kind: 'error', message: this.myZoneError(error) })
    });
  }

  isSelectedForComparison(zoneId: number | undefined): boolean {
    return zoneId !== undefined && this.compareDraft.zoneIds.includes(zoneId);
  }

  toggleComparedZone(zoneId: number | undefined, selected: boolean): void {
    if (zoneId === undefined) return;
    const others = this.compareDraft.zoneIds.filter(id => id !== zoneId);
    this.compareDraft.zoneIds = selected ? [...others, zoneId] : others;
  }

  compareZones(): void {
    const { zoneIds, indicator, from, to } = this.compareDraft;
    if (zoneIds.length < 2) {
      this.comparison.set({ kind: 'error', message: 'Select at least two zones to compare.' });
      return;
    }
    if (from && to && from > to) {
      this.comparison.set({ kind: 'error', message: 'The start date must be on or before the end date.' });
      return;
    }
    this.comparison.set({ kind: 'loading' });
    this.zones.compareZones(zoneIds, indicator, from || undefined, to || undefined).subscribe({
      next: data => this.comparison.set({ kind: 'ready', data }),
      error: (error: unknown) => this.comparison.set({
        kind: 'error',
        message: this.serverMessage(error) || 'Could not compare the zones. Try again.'
      })
    });
  }

  readingStatusLabel(status: ReadingStatus): string {
    switch (status) {
      case 'good': return 'Good';
      case 'near-limit': return 'Near limit';
      case 'alert': return 'Alert';
      case 'unconfigured': return 'No threshold';
      case 'check': return 'Check reading';
    }
  }

  formatValue(value: number | null, unit: string): string {
    return value === null ? 'No data' : `${value} ${unit}`;
  }

  unitForIndicator(indicator: Indicator): string {
    if (indicator === Indicator.NOISE_DB) return 'dB';
    if (indicator === Indicator.CO2) return 'ppm';
    return 'µg/m³';
  }

  createZone(): void {
    const name = this.zoneDraft.name.trim();
    if (!name) return;
    const zone: Pick<Zone, 'name'> = { name };
    this.save(this.zones.createZone(zone), 'Zone created.', () => {
      this.zoneDraft.name = '';
    });
  }

  createStation(): void {
    const zoneId = this.stationDraft.zoneId;
    if (!this.stationDraft.code.trim() || !this.stationDraft.name.trim() || zoneId === null) return;
    const station: MonitoringStation = {
      ...this.stationDraft,
      code: this.stationDraft.code.trim(),
      name: this.stationDraft.name.trim(),
      status: StationStatus.ACTIVE,
      zoneId
    };
    this.save(this.stations.createStation(station), 'Monitoring station created.', () => {
      this.stationDraft.code = '';
      this.stationDraft.name = '';
      this.stationDraft.zoneId = null;
    });
  }

  createThreshold(): void {
    if (this.thresholdDraft.maxValue <= 0) return;
    const threshold: Threshold = {
      ...this.thresholdDraft,
      unit: this.unitForIndicator(this.thresholdDraft.indicator),
      direction: this.thresholdDraft.direction,
      active: true
    };
    this.save(this.thresholds.createThreshold(threshold), 'Active threshold created.', () => undefined);
  }

  toggleStation(station: MonitoringStation): void {
    if (!this.auth.staff() || station.id === undefined) return;
    const status = station.status === StationStatus.ACTIVE ? StationStatus.INACTIVE : StationStatus.ACTIVE;
    const message = status === StationStatus.ACTIVE ? 'Station feed resumed.' : 'Station removed from the active feed. Existing readings remain stored.';
    this.save(this.stations.updateStatus(station.id, status), message, () => undefined);
  }

  editStation(station: MonitoringStation): void {
    if (!this.auth.staff() || station.id === undefined) return;
    this.editingStationId = station.id;
    this.stationEditDraft = {
      code: station.code,
      name: station.name,
      latitude: station.latitude,
      longitude: station.longitude,
      samplingIntervalSec: station.samplingIntervalSec,
      zoneId: station.zoneId
    };
  }

  saveStation(station: MonitoringStation): void {
    const { code, name, latitude, longitude, samplingIntervalSec, zoneId } = this.stationEditDraft;
    if (!this.auth.staff() || station.id === undefined || !code.trim() || !name.trim()
        || !Number.isFinite(latitude) || latitude < -90 || latitude > 90
        || !Number.isFinite(longitude) || longitude < -180 || longitude > 180
        || !Number.isInteger(samplingIntervalSec) || samplingIntervalSec < 1 || zoneId === null) return;
    const updated: MonitoringStation = {
      ...station,
      code: code.trim(),
      name: name.trim(),
      latitude,
      longitude,
      samplingIntervalSec,
      zoneId
    };
    this.save(this.stations.updateStation(station.id, updated), 'Monitoring station updated.', () => {
      this.editingStationId = null;
    });
  }

  cancelStationEdit(): void {
    this.editingStationId = null;
  }

  toggleThreshold(threshold: Threshold): void {
    if (!this.auth.staff() || threshold.id === undefined) return;
    const updated = { ...threshold, active: !threshold.active };
    const message = updated.active
      ? `${threshold.indicator} readings resumed on active stations.`
      : `${threshold.indicator} removed from the active feed. Existing readings remain stored.`;
    this.save(this.thresholds.updateThreshold(threshold.id, updated), message, () => undefined);
  }

  editThreshold(threshold: Threshold): void {
    if (!this.auth.staff() || threshold.id === undefined) return;
    this.editingThresholdId = threshold.id;
    this.thresholdEditDraft = {
      maxValue: threshold.maxValue,
      severity: threshold.severity === AlertSeverity.MEDIUM ? null : threshold.severity,
      direction: threshold.direction ?? ThresholdDirection.ABOVE
    };
  }

  saveThreshold(threshold: Threshold): void {
    const { maxValue, severity, direction } = this.thresholdEditDraft;
    if (!this.auth.staff() || threshold.id === undefined || severity === null
        || !Number.isFinite(maxValue) || maxValue <= 0) return;
    const updated: Threshold = { ...threshold, maxValue, severity, direction };
    this.save(this.thresholds.updateThreshold(threshold.id, updated), 'Threshold updated.', () => {
      this.editingThresholdId = null;
    });
  }

  cancelThresholdEdit(): void {
    this.editingThresholdId = null;
  }

  deleteReading(reading: LatestReading): void {
    if (reading.id === undefined || !this.auth.roles().includes('ADMIN')) return;
    if (!window.confirm(`Delete the latest ${reading.indicator} reading from ${reading.stationName}?`)) return;
    this.save(this.measurements.deleteReading(reading.id), 'Reading deleted.', () => undefined);
  }

  /** OPEN -> ACKNOWLEDGED: an agent has seen the alert and is dealing with it. */
  acknowledgeAlert(alert: PollutionAlert): void {
    if (!this.auth.staff() || alert.id === undefined) return;
    this.save(this.alerts.updateAlertStatus(alert.id, AlertStatus.ACKNOWLEDGED),
      `${alert.indicator} alert acknowledged.`, () => undefined, 'alerts');
  }

  /** OPEN or ACKNOWLEDGED -> RESOLVED. MS4 publishes PollutionAlertResolved on RabbitMQ. */
  resolveAlert(alert: PollutionAlert): void {
    if (!this.auth.staff() || alert.id === undefined) return;
    this.save(this.alerts.updateAlertStatus(alert.id, AlertStatus.RESOLVED),
      `${alert.indicator} alert resolved.`, () => undefined, 'alerts');
  }

  generateReport(): void {
    const { zoneId, indicator, periodStart, periodEnd } = this.reportDraft;
    if (!this.auth.staff() || zoneId === null || !periodStart || !periodEnd) return;
    if (periodStart > periodEnd) {
      this.messageScope = 'reports';
      this.actionMessage = '';
      this.actionError = 'The start date must be on or before the end date.';
      return;
    }
    this.save(this.reports.generateReport({ zoneId, indicator, periodStart, periodEnd }),
      'Report generated.', () => undefined, 'reports');
  }

  /** History & trends: the readings of one station and indicator over the chosen period. */
  loadHistory(stations: MonitoringStation[], thresholds: Threshold[]): void {
    const { stationId, indicator, hours } = this.historyDraft;
    const station = stations.find(s => s.id === stationId);
    if (!station || station.id === undefined) {
      this.history.set({ kind: 'error', message: 'Select a station.' });
      return;
    }
    const threshold = thresholds.find(t => t.indicator === indicator && t.active);
    const period = this.historyPeriods.find(p => p.hours === hours)?.label.toLowerCase() ?? `last ${hours} hours`;
    const from = toLocalDateTime(new Date(Date.now() - hours * 3_600_000));
    this.hoverIndex.set(null);
    this.history.set({ kind: 'loading' });
    this.measurements.getHistory(station.id, indicator, from).subscribe({
      next: readings => this.history.set({
        kind: 'ready',
        data: buildHistoryView(readings, `${indicator} at ${station.name}, ${period}`,
          this.unitForIndicator(indicator), threshold?.maxValue ?? null,
          threshold?.direction ?? ThresholdDirection.ABOVE)
      }),
      error: (error: unknown) => this.history.set({
        kind: 'error',
        message: this.serverMessage(error) || 'Could not load the history. Try again.'
      })
    });
  }

  hoverPoint(view: HistoryView): ChartPoint | null {
    const index = this.hoverIndex();
    return index === null ? null : view.points[index] ?? null;
  }

  /** Crosshair: snaps to the reading closest to the pointer. */
  onChartPointer(event: PointerEvent, view: HistoryView): void {
    const svg = (event.currentTarget as SVGElement).ownerSVGElement;
    if (!svg) return;
    const box = svg.getBoundingClientRect();
    this.hoverIndex.set(nearestPointIndex(view.points, (event.clientX - box.left) * CHART.width / box.width));
  }

  /** Keyboard access to the same readout: arrow keys move along the readings. */
  moveHover(event: KeyboardEvent, view: HistoryView): void {
    if (!view.points.length || (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight')) return;
    event.preventDefault();
    const current = this.hoverIndex() ?? (event.key === 'ArrowLeft' ? view.points.length : -1);
    const next = current + (event.key === 'ArrowLeft' ? -1 : 1);
    this.hoverIndex.set(Math.min(view.points.length - 1, Math.max(0, next)));
  }

  private save<T>(request: Observable<T>, successMessage: string, reset: () => void,
                  scope: MessageScope = 'management'): void {
    this.messageScope = scope;
    this.actionMessage = '';
    this.actionError = '';
    this.saving = true;
    request.pipe(finalize(() => {
      this.saving = false;
      // Zoneless app: redraw now, so an error message does not wait for the next auto-refresh.
      this.changeDetector.markForCheck();
    })).subscribe({
      next: () => {
        reset();
        this.actionMessage = successMessage;
        this.refresh.next();
      },
      error: (error: unknown) => {
        this.actionError = this.mutationError(error);
      }
    });
  }

  private mutationError(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) {
      return 'Could not save the EcoCity data. Try again.';
    }
    if (error.status === 401) return 'Your session has expired. Sign in again.';
    if (error.status === 403) return 'Your role is not allowed to modify EcoCity data.';
    if (error.status === 409) {
      return this.serverMessage(error) || 'This change conflicts with existing data.';
    }
    return this.serverMessage(error) || 'Could not save the EcoCity data. Check the values and try again.';
  }

  private myZoneError(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 503) {
        return 'The Citizen service (MS1) is unavailable, so your neighborhood is unknown for now. '
          + 'The city-wide data below is still up to date.';
      }
      if (error.status === 401) return 'Your session has expired. Sign in again.';
      if (error.status === 403) return 'Your role cannot view zone conditions.';
    }
    return this.serverMessage(error) || 'Could not load the conditions of your zone. Try again.';
  }

  /** Message sent by EcoCity: "detail" of the Problem Details body. */
  private serverMessage(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) return '';
    if (typeof error.error === 'string') return error.error;
    return error.error?.detail || error.error?.message || '';
  }

  private readCitizenProfileId(): number | null {
    const subject = this.auth.subject;
    if (!subject) return null;
    const id = Number(localStorage.getItem(CITIZEN_PROFILE_KEY_PREFIX + subject));
    return Number.isInteger(id) && id > 0 ? id : null;
  }
}