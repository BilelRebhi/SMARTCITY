import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { Incident } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { AgentApiService } from '../../../services/agent-api.service';

/** Agent page (sidebar > Review Queue): all REPORTED incidents waiting validation. */
@Component({
  selector: 'app-agent-queue',
  imports: [RouterLink, DatePipe],
  templateUrl: './agent-queue.html',
  styleUrls: ['./agent-queue.css', '../../../shared/urban-shared.css']
})
export class AgentQueue implements OnInit {
  private readonly service = inject(AgentApiService);

  readonly incidents = signal<Incident[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getReviewQueue().subscribe({
      next: list => { this.incidents.set(list); this.loading.set(false); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }
}
