import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { Incident } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { CitizenApiService } from '../../../services/citizen-api.service';
import { OfflineDraft, OfflineDraftService } from '../../../services/offline-draft.service';
import { MiniChart } from '../../../components/mini-chart/mini-chart';

/** Citizen page (sidebar > My Reports & Tracking): every report with its live status. */
@Component({
  selector: 'app-citizen-my-reports',
  imports: [RouterLink, DatePipe, FormsModule, MiniChart],
  templateUrl: './citizen-my-reports.html',
  styleUrls: ['./citizen-my-reports.css', '../../../shared/urban-shared.css']
})
export class CitizenMyReports implements OnInit {
  private readonly service = inject(CitizenApiService);
  readonly offline = inject(OfflineDraftService);

  readonly incidents = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly statusFilter = signal<string>('');

  readonly filters = ['', 'REPORTED', 'ACCEPTED', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'VERIFIED', 'REJECTED'];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getMyIncidents().subscribe({
      next: list => { this.incidents.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  get visible(): Incident[] {
    const f = this.statusFilter();
    return f ? this.incidents().filter(i => i.status === f) : this.incidents();
  }

  statusSlices() {
    const colors: Record<string, string> = {
      REPORTED: '#ff7a45', ACCEPTED: '#00a8e8', ASSIGNED: '#7c5cff', IN_PROGRESS: '#0a7dcc',
      RESOLVED: '#1fbf8f', VERIFIED: '#0d9d6c', CLOSED: '#7d94a8', REJECTED: '#ff5d73', REOPENED: '#ff5d73'
    };
    const counts = new Map<string, number>();
    for (const i of this.incidents()) counts.set(i.status, (counts.get(i.status) || 0) + 1);
    return [...counts.entries()].map(([label, value]) => ({
      label: label.replace('_', ' '), value, color: colors[label] || '#0891b2'
    }));
  }

  /** Sync one offline draft now that we are back online. */
  syncDraft(draft: OfflineDraft): void {
    if (draft.latitude === null || draft.longitude === null) {
      this.error.set('Draft ' + draft.localId + ' has no pinned location — reopen the report wizard to pin it, then save again.');
      return;
    }
    this.service.reportIncident({
      title: draft.title,
      description: draft.description,
      category: draft.category,
      latitude: draft.latitude,
      longitude: draft.longitude,
      address: draft.address,
      citizenId: this.service.citizenId,
      citizenName: 'Youssef Citizen',
      photoUrls: draft.photoUrls,
      danger: draft.danger,
      structuredDetails: draft.structuredDetails ?? undefined
    }).subscribe({
      next: () => { this.offline.markSynced(draft.localId); this.load(); },
      error: err => this.error.set(UrbanIncidentService.errorMessage(err))
    });
  }

  removeDraft(localId: string): void {
    this.offline.remove(localId);
  }
}
