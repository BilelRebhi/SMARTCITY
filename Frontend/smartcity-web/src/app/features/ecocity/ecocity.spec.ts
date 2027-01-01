import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { of, throwError } from 'rxjs';
import { apiToken, AuthService } from '../../auth';
import { EcoCity } from './ecocity';
import { MeasurementService } from './core/services/measurement.service';
import { MonitoringStationService } from './core/services/monitoring-station.service';
import { PollutionAlertService } from './core/services/pollution-alert.service';
import { ThresholdService } from './core/services/threshold.service';
import { ZoneService } from './core/services/zone.service';
import { EnvReportService } from './core/services/env-report.service';
import { AlertSeverity, AlertStatus, Indicator, StationStatus, ThresholdDirection } from './shared/models/enums.model';
import { MonitoringStation } from './shared/models/monitoring-station.model';
import { Threshold } from './shared/models/threshold.model';

describe('EcoCity monitoring', () => {
  it('uses the shared bearer token on all dashboard requests and displays the results', async () => {
    TestBed.configureTestingModule({
      imports: [EcoCity],
      providers: [
        provideHttpClient(withInterceptors([apiToken])), provideHttpClientTesting(),
        { provide: AuthService, useValue: { accessToken: async () => 'test-token', staff: () => true, roles: () => [] } }
      ]
    });
    const fixture = TestBed.createComponent(EcoCity);
    const http = TestBed.inject(HttpTestingController);
    await new Promise(resolve => setTimeout(resolve, 0));
    const responses = {
      zones: [{ id: 1, name: 'North', district: 'Centre' }],
      'monitoring-stations': [
        { id: 2, code: 'PARK-1', name: 'Park', zoneId: 1, status: 'ACTIVE', latitude: 36.8, longitude: 10.1, samplingIntervalSec: 10 },
        { id: 3, code: 'OFF-1', name: 'Inactive sensor', zoneId: 1, status: 'INACTIVE', latitude: 36.9, longitude: 10.2, samplingIntervalSec: 10 }
      ],
      'pollution-alerts?status=OPEN,ACKNOWLEDGED': [{ id: 3, zoneId: 1, indicator: 'PM10', severity: 'HIGH' }],
      'readings/latest': [
        { id: 10, stationId: 2, indicator: 'PM10', value: 30, unit: 'µg/m³', quality: 'VALID', recordedAt: '2027-01-01T09:00:00' },
        { id: 4, stationId: 2, indicator: 'PM10', value: 55, unit: 'µg/m³', quality: 'VALID', recordedAt: '2027-01-01T10:00:00' },
        { id: 6, stationId: 2, indicator: 'NO2', value: 30, unit: 'µg/m³', quality: 'VALID', recordedAt: '2027-01-01T10:00:00' },
        { id: 7, stationId: 2, indicator: 'CO2', value: 800, unit: 'ppm', quality: 'VALID', recordedAt: '2027-01-01T10:00:00' },
        { id: 11, stationId: 2, indicator: 'PM2_5', value: 12, unit: 'µg/m³', quality: 'VALID', recordedAt: '2027-01-01T10:00:00' },
        { id: 13, stationId: 3, indicator: 'PM10', value: 35, unit: 'µg/m³', quality: 'VALID', recordedAt: '2027-01-01T11:00:00' }
      ],
      thresholds: [
        { id: 5, indicator: 'PM10', maxValue: 50, unit: 'µg/m³', severity: 'HIGH', direction: 'ABOVE', active: true },
        { id: 8, indicator: 'NO2', maxValue: 40, unit: 'µg/m³', severity: 'LOW', direction: 'ABOVE', active: true },
        { id: 9, indicator: 'CO2', maxValue: 1000, unit: 'ppm', severity: 'HIGH', direction: 'BELOW', active: true },
        { id: 12, indicator: 'PM2_5', maxValue: 25, unit: 'µg/m³', severity: 'LOW', direction: 'ABOVE', active: false }
      ],
      'environmental-reports': []
    };
    for (const [path, data] of Object.entries(responses)) {
      const req = http.expectOne('/api/ecocity/' + path);
      expect(req.request.headers.get('Authorization')).toBe('Bearer test-token');
      req.flush(data);
    }
    http.verify();
    fixture.detectChanges();
    for (const label of ['North', 'Park', 'PM10', '55', 'Alert', 'NO2', 'CO2', '800', 'Auto-refreshes every 5 seconds']) {
      expect(fixture.nativeElement.textContent).toContain(label);
    }
    const latestReadings = fixture.nativeElement.querySelector('section.latest-readings') as HTMLElement;
    expect(latestReadings.textContent).not.toContain('PM2_5');
    expect(latestReadings.textContent).not.toContain('Inactive sensor');
    expect(latestReadings.querySelector('table tbody')?.querySelectorAll('tr').length).toBe(3);
    const severityOptions = fixture.nativeElement.querySelectorAll('select[name="thresholdSeverity"] option');
    expect(Array.from(severityOptions, (option: HTMLOptionElement) => option.textContent?.trim() ?? ''))
      .toEqual(['LOW', 'HIGH']);
    const root = fixture.nativeElement as HTMLElement;
    const co2Reading = root.querySelector<HTMLTableRowElement>(
      'section.latest-readings table tbody tr:nth-child(3)'
    );
    expect(co2Reading?.textContent).toContain('Alert');
    fixture.destroy();
  });

  it('lets authorized staff create a zone from the management form', () => {
    const zones = {
      getZones: vi.fn(() => of([])),
      createZone: vi.fn(() => of({ id: 8, name: 'South' }))
    };
    const stations = { getStations: vi.fn(() => of([])) };
    const alerts = { getActiveAlerts: vi.fn(() => of([])) };
    const measurements = { getLatestReadings: vi.fn(() => of([])) };
    const thresholds = {
      getThresholds: vi.fn(() => of([])),
      updateThreshold: vi.fn((_id: number, threshold: Threshold) => of(threshold))
    };
    TestBed.configureTestingModule({
      imports: [EcoCity],
      providers: [
        { provide: AuthService, useValue: { staff: () => true, roles: () => [] } },
        { provide: ZoneService, useValue: zones },
        { provide: MonitoringStationService, useValue: stations },
        { provide: PollutionAlertService, useValue: alerts },
        { provide: MeasurementService, useValue: measurements },
        { provide: ThresholdService, useValue: thresholds },
        { provide: EnvReportService, useValue: { getReports: () => of([]) } }
      ]
    });
    const fixture = TestBed.createComponent(EcoCity);
    const component = fixture.componentInstance;
    component.zoneDraft.name = 'South';

    component.createZone();
    fixture.detectChanges();

    expect(zones.createZone).toHaveBeenCalledWith({ name: 'South' });
    expect(component.actionMessage).toBe('Zone created.');
    expect(fixture.nativeElement.textContent).toContain('Manage environmental monitoring');

    const threshold: Threshold = {
      id: 9,
      indicator: Indicator.CO2,
      maxValue: 1000,
      unit: 'ppm',
      severity: AlertSeverity.HIGH,
      direction: ThresholdDirection.ABOVE,
      active: true
    };
    component.editThreshold(threshold);
    component.thresholdEditDraft.maxValue = 800;
    component.thresholdEditDraft.direction = ThresholdDirection.BELOW;
    component.thresholdEditDraft.severity = AlertSeverity.LOW;
    component.saveThreshold(threshold);
    expect(thresholds.updateThreshold).toHaveBeenLastCalledWith(9, {
      ...threshold,
      maxValue: 800,
      severity: AlertSeverity.LOW,
      direction: ThresholdDirection.BELOW
    });

    component.toggleThreshold({
      ...threshold,
      maxValue: 800,
      severity: AlertSeverity.LOW,
      direction: ThresholdDirection.BELOW
    });
    expect(thresholds.updateThreshold).toHaveBeenLastCalledWith(9, {
      ...threshold,
      maxValue: 800,
      severity: AlertSeverity.LOW,
      direction: ThresholdDirection.BELOW,
      active: false
    });
  });

  it('sends the selected Below direction when saving a threshold from the edit row', async () => {
    const threshold: Threshold = {
      id: 21,
      indicator: Indicator.CO2,
      maxValue: 1000,
      unit: 'ppm',
      severity: AlertSeverity.HIGH,
      direction: ThresholdDirection.ABOVE,
      active: true
    };
    const thresholds = {
      getThresholds: vi.fn(() => of([threshold])),
      updateThreshold: vi.fn((_id: number, updated: Threshold) => of(updated))
    };
    TestBed.configureTestingModule({
      imports: [EcoCity],
      providers: [
        { provide: AuthService, useValue: { staff: () => true, roles: () => [] } },
        { provide: ZoneService, useValue: { getZones: () => of([]) } },
        { provide: MonitoringStationService, useValue: { getStations: () => of([]) } },
        { provide: PollutionAlertService, useValue: { getActiveAlerts: () => of([]) } },
        { provide: MeasurementService, useValue: { getLatestReadings: () => of([]) } },
        { provide: ThresholdService, useValue: thresholds },
        { provide: EnvReportService, useValue: { getReports: () => of([]) } }
      ]
    });
    const fixture = TestBed.createComponent(EcoCity);
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();

    const root = fixture.nativeElement as HTMLElement;
    root.querySelector<HTMLButtonElement>('.threshold-table tbody button')!.click();
    fixture.detectChanges();
    const directionSelect = root.querySelector<HTMLSelectElement>('select[name="editDirection"]')!;
    const belowOption = Array.from(directionSelect.options)
      .find(option => option.textContent?.includes('Below threshold'))!;
    directionSelect.value = belowOption.value;
    directionSelect.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    root.querySelector<HTMLButtonElement>('.threshold-table tbody button:not(.secondary)')!.click();
    expect(thresholds.updateThreshold).toHaveBeenCalledWith(21, {
      ...threshold,
      direction: ThresholdDirection.BELOW
    });
    fixture.destroy();
  });

  it('lets staff edit station details and remove or resume its feed', async () => {
    const station: MonitoringStation = {
      id: 31,
      code: 'PARK-1',
      name: 'Park',
      latitude: 36.8,
      longitude: 10.1,
      samplingIntervalSec: 10,
      status: StationStatus.ACTIVE,
      zoneId: 1
    };
    const stations = {
      getStations: vi.fn(() => of([station])),
      updateStation: vi.fn((_id: number, updated: MonitoringStation) => of(updated)),
      updateStatus: vi.fn((_id: number, status: StationStatus) => of({ ...station, status }))
    };
    TestBed.configureTestingModule({
      imports: [EcoCity],
      providers: [
        { provide: AuthService, useValue: { staff: () => true, roles: () => [] } },
        { provide: ZoneService, useValue: { getZones: () => of([{ id: 1, name: 'North' }]) } },
        { provide: MonitoringStationService, useValue: stations },
        { provide: PollutionAlertService, useValue: { getActiveAlerts: () => of([]) } },
        { provide: MeasurementService, useValue: { getLatestReadings: () => of([]) } },
        { provide: ThresholdService, useValue: { getThresholds: () => of([]) } },
        { provide: EnvReportService, useValue: { getReports: () => of([]) } }
      ]
    });
    const fixture = TestBed.createComponent(EcoCity);
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();

    const root = fixture.nativeElement as HTMLElement;
    const stationTable = root.querySelector('.station-table') as HTMLTableElement;
    expect(stationTable.textContent).toContain('Remove from feed');
    expect(stationTable.textContent).not.toContain('Pause station readings');

    stationTable.querySelector<HTMLButtonElement>('tbody button')!.click();
    fixture.detectChanges();
    const nameInput = stationTable.querySelector<HTMLInputElement>('input[name="editStationName"]')!;
    nameInput.value = 'Garden Park';
    nameInput.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    stationTable.querySelector<HTMLButtonElement>('tbody button:not(.secondary)')!.click();

    expect(stations.updateStation).toHaveBeenCalledWith(31, {
      ...station,
      name: 'Garden Park'
    });

    fixture.componentInstance.toggleStation(station);
    expect(stations.updateStatus).toHaveBeenLastCalledWith(31, StationStatus.INACTIVE);
    fixture.componentInstance.toggleStation({ ...station, status: StationStatus.INACTIVE });
    expect(stations.updateStatus).toHaveBeenLastCalledWith(31, StationStatus.ACTIVE);
    fixture.destroy();
  });

  describe('citizen views', () => {
    const profileKey = 'smartcity.profile.citizen-1';
    afterEach(() => localStorage.removeItem(profileKey));

    function createPage(zoneService: Partial<Record<keyof ZoneService, unknown>>, subject?: string) {
      TestBed.configureTestingModule({
        imports: [EcoCity],
        providers: [
          { provide: AuthService, useValue: { subject, staff: () => false, roles: () => ['CITIZEN'] } },
          { provide: ZoneService, useValue: zoneService },
          { provide: MonitoringStationService, useValue: { getStations: () => of([]) } },
          { provide: PollutionAlertService, useValue: { getActiveAlerts: () => of([]) } },
          { provide: MeasurementService, useValue: { getLatestReadings: () => of([]) } },
          { provide: ThresholdService, useValue: { getThresholds: () => of([]) } },
          { provide: EnvReportService, useValue: { getReports: () => of([]) } }
        ]
      });
      return TestBed.createComponent(EcoCity);
    }

    it('shows the conditions of the zone saved in the citizen profile', async () => {
      localStorage.setItem(profileKey, '7');
      const zones = {
        getZones: () => of([]),
        getMyZoneConditions: vi.fn(() => of({
          zoneId: 2,
          zoneName: 'Lac 2',
          openAlerts: 1,
          latestReadings: [{ id: 40, stationId: 3, stationCode: 'LAC2-01', indicator: Indicator.NOISE_DB,
            value: 58.2, unit: 'dB', recordedAt: '2027-01-01T10:15:00' }]
        }))
      };
      const fixture = createPage(zones, 'citizen-1');
      await new Promise(resolve => setTimeout(resolve, 0));
      fixture.detectChanges();

      expect(zones.getMyZoneConditions).toHaveBeenCalledWith(7);
      const myZone = (fixture.nativeElement as HTMLElement).querySelector('section.my-zone')!;
      for (const text of ['Lac 2', '1 open alert', 'NOISE_DB', '58.2 dB', 'LAC2-01', '01/01/2027 10:15']) {
        expect(myZone.textContent).toContain(text);
      }
      fixture.destroy();
    });

    it('explains that the Citizen service is down and keeps the city-wide data', async () => {
      localStorage.setItem(profileKey, '7');
      const zones = {
        getZones: () => of([]),
        getMyZoneConditions: () => throwError(() => new HttpErrorResponse({ status: 503 }))
      };
      const fixture = createPage(zones, 'citizen-1');
      await new Promise(resolve => setTimeout(resolve, 0));
      fixture.detectChanges();

      const root = fixture.nativeElement as HTMLElement;
      expect(root.querySelector('section.my-zone')!.textContent).toContain('Citizen service (MS1) is unavailable');
      expect(root.textContent).toContain('Latest readings');
      fixture.destroy();
    });

    it('asks for a citizen profile when none is saved', async () => {
      const zones = { getZones: () => of([]), getMyZoneConditions: vi.fn() };
      const fixture = createPage(zones, 'citizen-1');
      await new Promise(resolve => setTimeout(resolve, 0));
      fixture.detectChanges();

      expect(zones.getMyZoneConditions).not.toHaveBeenCalled();
      expect((fixture.nativeElement as HTMLElement).querySelector('section.my-zone')!.textContent)
        .toContain('Citizen participation');
      fixture.destroy();
    });

    it('compares the selected neighborhoods', async () => {
      const zones = {
        getZones: () => of([{ id: 1, name: 'Centre' }, { id: 2, name: 'Lac 2' }]),
        compareZones: vi.fn(() => of({
          indicator: Indicator.NOISE_DB,
          unit: 'dB',
          from: '2026-12-26',
          to: '2027-01-01',
          zones: [
            { zoneId: 1, zoneName: 'Centre', average: 61.4, max: 70, latest: 63, readingCount: 12, openAlerts: 2 },
            { zoneId: 2, zoneName: 'Lac 2', average: null, max: null, latest: null, readingCount: 0, openAlerts: 0 }
          ]
        }))
      };
      const fixture = createPage(zones);
      await new Promise(resolve => setTimeout(resolve, 0));
      fixture.detectChanges();
      const component = fixture.componentInstance;

      component.toggleComparedZone(1, true);
      component.compareZones();
      fixture.detectChanges();
      expect(zones.compareZones).not.toHaveBeenCalled();
      expect(fixture.nativeElement.querySelector('section.compare').textContent).toContain('at least two zones');

      component.toggleComparedZone(2, true);
      component.compareDraft.indicator = Indicator.NOISE_DB;
      component.compareZones();
      fixture.detectChanges();

      expect(zones.compareZones).toHaveBeenCalledWith([1, 2], Indicator.NOISE_DB, undefined, undefined);
      const table = fixture.nativeElement.querySelector('.comparison-table') as HTMLTableElement;
      expect(table.textContent).toContain('61.4 dB');
      expect(table.textContent).toContain('No data');
      expect(table.querySelectorAll('tbody tr').length).toBe(2);
      fixture.destroy();
    });
  });
});

describe('EcoCity zone service', () => {
  it('sends the citizen profile id to MS4 and the comparison filters as query parameters', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const service = TestBed.inject(ZoneService);
    const http = TestBed.inject(HttpTestingController);

    service.getMyZoneConditions(7).subscribe();
    const myZone = http.expectOne('/api/ecocity/zones/my-zone/conditions');
    expect(myZone.request.headers.get('X-Citizen-Id')).toBe('7');
    myZone.flush({});

    service.compareZones([1, 2], Indicator.PM10, '2026-12-26').subscribe();
    const compare = http.expectOne(request => request.url === '/api/ecocity/zones/compare');
    expect(compare.request.params.get('zoneIds')).toBe('1,2');
    expect(compare.request.params.get('indicator')).toBe('PM10');
    expect(compare.request.params.get('from')).toBe('2026-12-26');
    expect(compare.request.params.has('to')).toBe(false);
    compare.flush({});
    http.verify();
  });
});

describe('EcoCity alerts, reports and history', () => {
  const park: MonitoringStation = {
    id: 2, code: 'PARK-1', name: 'Park', latitude: 36.8, longitude: 10.1,
    samplingIntervalSec: 10, status: StationStatus.ACTIVE, zoneId: 1
  };
  const pm10Limit: Threshold = {
    id: 5, indicator: Indicator.PM10, maxValue: 50, unit: 'µg/m³',
    severity: AlertSeverity.HIGH, direction: ThresholdDirection.ABOVE, active: true
  };

  async function createPage(options: {
    staff: boolean;
    alerts?: object;
    reports?: object;
    measurements?: object;
  }) {
    TestBed.configureTestingModule({
      imports: [EcoCity],
      providers: [
        { provide: AuthService, useValue: { staff: () => options.staff, roles: () => [] } },
        { provide: ZoneService, useValue: { getZones: () => of([{ id: 1, name: 'North' }]) } },
        { provide: MonitoringStationService, useValue: { getStations: () => of([park]) } },
        { provide: PollutionAlertService, useValue: options.alerts ?? { getActiveAlerts: () => of([]) } },
        { provide: MeasurementService, useValue: options.measurements ?? { getLatestReadings: () => of([]) } },
        { provide: ThresholdService, useValue: { getThresholds: () => of([pm10Limit]) } },
        { provide: EnvReportService, useValue: options.reports ?? { getReports: () => of([]) } }
      ]
    });
    const fixture = TestBed.createComponent(EcoCity);
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();
    return fixture;
  }

  it('lets staff acknowledge then resolve an active alert', async () => {
    const alert = {
      id: 7, zoneId: 1, indicator: Indicator.PM10, severity: AlertSeverity.HIGH, status: AlertStatus.OPEN,
      value: 69, thresholdValue: 60, thresholdDirection: ThresholdDirection.ABOVE, triggeredAt: '2027-01-01T10:00:00'
    };
    const alerts = {
      getActiveAlerts: () => of([alert]),
      updateAlertStatus: vi.fn((_id: number, status: AlertStatus) => of({ ...alert, status }))
    };
    const fixture = await createPage({ staff: true, alerts });
    const section = (fixture.nativeElement as HTMLElement).querySelector('section.alerts')!;
    expect(section.textContent).toContain('Open');
    expect(section.textContent).toContain('above 60');

    const buttons = () => Array.from(section.querySelectorAll('button'));
    buttons().find(button => button.textContent?.includes('Acknowledge'))!.click();
    fixture.detectChanges();
    expect(alerts.updateAlertStatus).toHaveBeenLastCalledWith(7, AlertStatus.ACKNOWLEDGED);
    expect(section.textContent).toContain('PM10 alert acknowledged.');

    buttons().find(button => button.textContent?.includes('Resolve'))!.click();
    expect(alerts.updateAlertStatus).toHaveBeenLastCalledWith(7, AlertStatus.RESOLVED);
    fixture.destroy();
  });

  it('shows alerts to citizens without action buttons', async () => {
    const alerts = { getActiveAlerts: () => of([{ id: 7, zoneId: 1, indicator: Indicator.NO2, status: AlertStatus.ACKNOWLEDGED }]) };
    const fixture = await createPage({ staff: false, alerts });
    const section = (fixture.nativeElement as HTMLElement).querySelector('section.alerts')!;

    expect(section.textContent).toContain('Acknowledged');
    expect(section.querySelectorAll('button').length).toBe(0);
    fixture.destroy();
  });

  it('lets staff generate a report and lists the reports', async () => {
    const reports = {
      getReports: () => of([{ id: 1, zoneId: 1, zoneName: 'North', indicator: Indicator.PM10,
        periodStart: '2026-12-26', periodEnd: '2027-01-01', avgValue: 48.345, maxValue: 69 }]),
      generateReport: vi.fn(() => of({}))
    };
    const fixture = await createPage({ staff: true, reports });
    const component = fixture.componentInstance;
    const section = (fixture.nativeElement as HTMLElement).querySelector('section.reports')!;
    expect(section.querySelector('tbody')!.textContent).toContain('48.3');

    component.reportDraft.zoneId = 1;
    component.reportDraft.periodStart = '2026-12-26';
    component.reportDraft.periodEnd = '2027-01-01';
    component.generateReport();
    fixture.detectChanges();

    expect(reports.generateReport).toHaveBeenCalledWith({
      zoneId: 1, indicator: Indicator.PM10, periodStart: '2026-12-26', periodEnd: '2027-01-01'
    });
    expect(section.textContent).toContain('Report generated.');
    fixture.destroy();
  });

  it('draws the history of a station with its limit, readout and table', async () => {
    const measurements = {
      getLatestReadings: () => of([]),
      getHistory: vi.fn(() => of([
        { id: 3, stationId: 2, indicator: Indicator.PM10, value: 69, unit: 'µg/m³', recordedAt: '2027-01-01T10:20:00.1234567', quality: 'VALID' },
        { id: 2, stationId: 2, indicator: Indicator.PM10, value: 45, unit: 'µg/m³', recordedAt: '2027-01-01T10:10:00', quality: 'VALID' },
        { id: 1, stationId: 2, indicator: Indicator.PM10, value: 27.5, unit: 'µg/m³', recordedAt: '2027-01-01T10:00:00', quality: 'VALID' }
      ]))
    };
    const fixture = await createPage({ staff: false, measurements });
    const component = fixture.componentInstance;

    component.historyDraft.stationId = 2;
    component.loadHistory([park], [pm10Limit]);
    fixture.detectChanges();

    expect(measurements.getHistory).toHaveBeenCalledWith(2, Indicator.PM10, expect.stringMatching(/^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d$/));
    const section = (fixture.nativeElement as HTMLElement).querySelector('section.history')!;
    expect(section.textContent).toContain('PM10 at Park, last hour');
    expect(section.textContent).toContain('3 readings · min 27.5 · average 47.2 · max 69');
    expect(section.textContent).toContain('1 above the 50 µg/m³ limit');
    expect(section.querySelector('path.series')!.getAttribute('d')).toMatch(/^M[\d.]+,[\d.]+L/);
    expect(section.querySelector('.limit-label')!.textContent).toContain('Limit 50');
    expect(section.querySelectorAll('.history-table tbody tr').length).toBe(3);

    component.hoverIndex.set(2);
    fixture.detectChanges();
    expect(section.querySelector('.chart-tooltip')!.textContent).toContain('69 µg/m³');
    fixture.destroy();
  });
});