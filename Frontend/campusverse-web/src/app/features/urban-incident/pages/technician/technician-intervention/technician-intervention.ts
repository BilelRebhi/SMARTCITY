import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs/operators';
import { of } from 'rxjs';

import { Intervention, WorkOrder } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { TechnicianApiService } from '../../../services/technician-api.service';

/**
 * Technician page opened from My Work Orders:
 * start the intervention, move the progress ring while working,
 * then record the final result (incident -> RESOLVED, citizen can verify).
 */
@Component({
  selector: 'app-technician-intervention',
  imports: [RouterLink, DatePipe, FormsModule],
  templateUrl: './technician-intervention.html',
  styleUrls: ['./technician-intervention.css', '../../../shared/urban-shared.css']
})
export class TechnicianIntervention implements OnInit {
  private readonly service = inject(TechnicianApiService);
  private readonly route = inject(ActivatedRoute);

  readonly workOrder = signal<WorkOrder | null>(null);
  readonly intervention = signal<Intervention | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly busy = signal(false);

  readonly progress = signal(0);
  workDescription = '';
  result = '';
  readonly photoFiles = signal<File[]>([]);
  readonly photoPreviews = signal<string[]>([]);

  readonly CIRC = 2 * Math.PI * 62;

  private workOrderId = 0;

  ngOnInit(): void {
    this.workOrderId = Number(this.route.snapshot.paramMap.get('workOrderId'));
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.getWorkOrder(this.workOrderId).subscribe({
      next: wo => {
        this.workOrder.set(wo);
        this.service.getInterventionByWorkOrder(wo.id).subscribe({
          next: iv => {
            this.intervention.set(iv);
            this.progress.set(iv.progressPercent);
            this.workDescription = iv.workDescription || '';
            this.loading.set(false);
          },
          error: () => { this.intervention.set(null); this.loading.set(false); }
        });
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.loading.set(false); }
    });
  }

  ringOffset(pct: number): number {
    return this.CIRC * (1 - pct / 100);
  }

  start(): void {
    this.busy.set(true);
    this.error.set(null);
    this.service.startIntervention(this.workOrderId).subscribe({
      next: () => { this.success.set('Intervention started — the incident is now IN_PROGRESS. Move the ring as you work!'); this.busy.set(false); this.load(); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.busy.set(false); }
    });
  }

  saveProgress(): void {
    const iv = this.intervention();
    if (!iv) return;
    const pct = this.progress();
    if (pct >= 100) {
      this.error.set('Use the “Complete repair” section below to finish at 100% with a result.');
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.service.updateProgress(iv.id, { progressPercent: pct, workDescription: this.workDescription }).subscribe({
      next: updated => {
        this.intervention.set(updated);
        this.success.set(`Progress saved: ${pct}%.`);
        this.busy.set(false);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.busy.set(false); }
    });
  }

  onPhotosSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = input.files ? [...input.files] : [];
    this.photoFiles.set(files);
    const previews: string[] = [];
    files.forEach(f => {
      const reader = new FileReader();
      reader.onload = () => { previews.push(String(reader.result)); this.photoPreviews.set([...previews]); };
      reader.readAsDataURL(f);
    });
    if (!files.length) this.photoPreviews.set([]);
  }

  complete(): void {
    const iv = this.intervention();
    if (!iv) return;
    if (!this.result.trim()) {
      this.error.set('Write the final result before completing (what was done, materials, validation).');
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.service.completeIntervention(iv.id, {
      progressPercent: 100,
      result: this.result.trim(),
      workDescription: this.workDescription
    }).pipe(
      switchMap(done => {
        const files = this.photoFiles();
        if (!files.length) return of(done);
        return this.service.uploadInterventionPhotos(done.id, files);
      })
    ).subscribe({
      next: () => {
        this.success.set('Repair completed and recorded — the incident is RESOLVED and the citizen can verify the resolution.');
        this.busy.set(false);
        this.photoFiles.set([]);
        this.photoPreviews.set([]);
        this.load();
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.busy.set(false); }
    });
  }
}
