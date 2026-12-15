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
 * Technician page opened from My Work Orders ÔÇö designed phone-first:
 * big step buttons (On my way -> Arrived -> Repairing -> Done) instead of a slider.
 * Each step updates progress + duty status + citizen notifications on the backend.
 * Completion REQUIRES an "after" photo (shown beside the "before" photo).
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
  readonly beforePhoto = signal<string | null>(null);
  readonly blockedOpen = signal(false);
  blockedReason = 'Missing part';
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
        this.service.getIncident(wo.incidentId).subscribe({
          next: inc => this.beforePhoto.set(inc.photoUrls?.[0] ?? null),
          error: () => this.beforePhoto.set(null)
        });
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
      next: () => { this.success.set('Intervention started ÔÇö the incident is now IN_PROGRESS. Move the ring as you work!'); this.busy.set(false); this.load(); },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.busy.set(false); }
    });
  }

  /** Big step buttons: Arrived (50%) -> Repairing (75%). Progress + duty + citizen notification update automatically. */
  advanceTo(pct: number, description: string): void {
    const iv = this.intervention();
    if (!iv) return;
    this.busy.set(true);
    this.error.set(null);
    this.workDescription = description;
    this.service.updateProgress(iv.id, { progressPercent: pct, workDescription: description }).subscribe({
      next: updated => {
        this.intervention.set(updated);
        this.progress.set(pct);
        this.success.set(`Step saved: ${description} (${pct}%).`);
        this.busy.set(false);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.busy.set(false); }
    });
  }

  reportBlocked(): void {
    const iv = this.intervention();
    if (!iv) return;
    this.busy.set(true);
    this.error.set(null);
    this.service.updateProgress(iv.id, {
      progressPercent: this.progress(),
      workDescription: `BLOCKED (${this.blockedReason}): ${this.workDescription || 'need help on site'}`
    }).subscribe({
      next: updated => {
        this.intervention.set(updated);
        this.success.set(`Blocked reported (${this.blockedReason}) ÔÇö the responsible was notified.`);
        this.blockedOpen.set(false);
        this.busy.set(false);
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.busy.set(false); }
    });
  }

  hasAfterPhoto(): boolean {
    const iv = this.intervention();
    return this.photoFiles().length > 0 || (iv?.resultPhotoUrls?.length ?? 0) > 0;
  }

  navigateUrl(wo: WorkOrder): string {
    return `https://www.google.com/maps/dir/?api=1&destination=${wo.latitude},${wo.longitude}`;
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
    if (!this.hasAfterPhoto()) {
      this.error.set('Take an "after" photo first ÔÇö the citizen compares before/after to verify.');
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    const files = this.photoFiles();
    const uploadFirst = files.length ? this.service.uploadInterventionPhotos(iv.id, files) : of(iv);
    uploadFirst.pipe(
      switchMap(() => this.service.completeIntervention(iv.id, {
        progressPercent: 100,
        result: this.result.trim(),
        workDescription: this.workDescription
      }))
    ).subscribe({
      next: () => {
        this.success.set('Repair completed and recorded ÔÇö the incident is now TO VERIFY for the citizen.');
        this.busy.set(false);
        this.photoFiles.set([]);
        this.photoPreviews.set([]);
        this.load();
      },
      error: err => { this.error.set(UrbanIncidentService.errorMessage(err)); this.busy.set(false); }
    });
  }
}