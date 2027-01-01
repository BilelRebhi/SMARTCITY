import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router } from '@angular/router';

import { UrbanEvent } from '../../../models/urban-incident.model';
import { AdminApiService } from '../../../services/admin-api.service';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { MiniMap } from '../../../components/mini-map/mini-map';

/** Admin page (sidebar > Urban Events & Causes): Root Cause Detective. */
@Component({
  selector: 'app-admin-urban-events',
  imports: [DatePipe, MiniMap],
  templateUrl: './admin-urban-events.html',
  styleUrls: ['./admin-urban-events.css', '../../../shared/urban-shared.css']
})
export class AdminUrbanEvents implements OnInit {
  private readonly service = inject(AdminApiService);
  private readonly router = inject(Router);

  readonly events = signal<UrbanEvent[]>([]);
  readonly selected = signal<UrbanEvent | null>(null);
  readonly loading = signal(true);
  readonly detecting = signal(false);
  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.listUrbanEvents().subscribe({
      next: list => { this.events.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  detect(): void {
    this.detecting.set(true);
    this.error.set(null);
    this.message.set(null);
    this.service.detectUrbanEvents().subscribe({
      next: r => {
        this.detecting.set(false);
        this.message.set(r.created > 0
          ? `${r.created} new possible common-cause event(s) detected — review them below.`
          : 'No new common-cause pattern found in the last 12 hours.');
        this.load();
      },
      error: err => { this.detecting.set(false); this.error.set(UrbanIncidentService.errorMessage(err)); }
    });
  }

  open(event: UrbanEvent): void {
    this.service.getUrbanEvent(event.id).subscribe({
      next: full => this.selected.set(full),
      error: () => this.selected.set(event)
    });
  }

  confirm(event: UrbanEvent): void {
    this.service.confirmUrbanEvent(event.id).subscribe({ next: () => { this.load(); this.selected.set(null); this.message.set('Hypothesis confirmed.'); } });
  }

  reject(event: UrbanEvent): void {
    this.service.rejectUrbanEvent(event.id).subscribe({ next: () => { this.load(); this.selected.set(null); this.message.set('Hypothesis rejected — incidents were unlinked.'); } });
  }

  openIncident(id: number): void {
    this.router.navigate(['/urban-incident/admin/work-orders']);
  }

  typeIcon(type: string): string {
    return type === 'HEAVY_RAIN' ? '🌧️' : type === 'POWER_OUTAGE' ? '⚡' : '◎';
  }
}
