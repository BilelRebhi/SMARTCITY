import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { Incident } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';

/** Citizen page (sidebar > My Reports & Tracking): every report with its live status. */
@Component({
  selector: 'app-citizen-my-reports',
  imports: [RouterLink, DatePipe, FormsModule, UiIcon],
  templateUrl: './citizen-my-reports.html',
  styleUrls: ['./citizen-my-reports.css', '../../../shared/urban-shared.css']
})
export class CitizenMyReports implements OnInit {
  private readonly service = inject(UrbanIncidentService);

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
    this.service.getIncidentsByCitizen(this.service.citizenId).subscribe({
      next: list => { this.incidents.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  get visible(): Incident[] {
    const f = this.statusFilter();
    return f ? this.incidents().filter(i => i.status === f) : this.incidents();
  }
}
