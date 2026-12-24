import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, forkJoin, map, of, startWith, Subject, switchMap } from 'rxjs';
import { ZoneService } from './core/services/zone.service';
import { MonitoringStationService } from './core/services/monitoring-station.service';
import { PollutionAlertService } from './core/services/pollution-alert.service';

@Component({
  selector: 'app-ecocity',
  templateUrl: './ecocity.html',
  styleUrl: './ecocity.css'
})
export class EcoCity {
  private readonly zones = inject(ZoneService);
  private readonly stations = inject(MonitoringStationService);
  private readonly alerts = inject(PollutionAlertService);
  readonly refresh = new Subject<void>();
  readonly state = toSignal(this.refresh.pipe(
    startWith(undefined),
    switchMap(() => forkJoin({
      zones: this.zones.getZones(),
      stations: this.stations.getStations(),
      alerts: this.alerts.getOpenAlerts()
    }).pipe(
      map(data => ({
        kind: 'ready' as const,
        ...data,
        zoneNames: new Map(data.zones.map(z => [z.id, z.name]))
      })),
      catchError(error => of({kind: 'error' as const, message:
        error.status === 403 ? 'Your account does not have access to EcoCity.' :
        error.status === 401 ? 'Your session has expired. Sign in again.' :
        'Could not load environmental data. Check the connection and try again.'})),
      startWith({kind: 'loading' as const})
    ))
  ));
}