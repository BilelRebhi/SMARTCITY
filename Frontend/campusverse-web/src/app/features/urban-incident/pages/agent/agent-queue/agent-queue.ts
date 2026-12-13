import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { Incident } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';

/** Agent page (sidebar > Review Queue): all REPORTED incidents waiting validation. */
@Component({
  selector: 'app-agent-queue',
  imports: [RouterLink, DatePipe, UiIcon],
  templateUrl: './agent-queue.html',
  styleUrls: ['./agent-queue.css', '../../../shared/urban-shared.css']
})
export class AgentQueue implements OnInit {
  private readonly service = inject(UrbanIncidentService);

  readonly incidents = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getAgentQueue().subscribe({
      next: list => { this.incidents.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }
}
