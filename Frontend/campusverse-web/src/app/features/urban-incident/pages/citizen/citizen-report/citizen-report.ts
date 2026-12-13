import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { switchMap } from 'rxjs/operators';

import { DEMO_CITIZEN_NAME, INCIDENT_CATEGORIES } from '../../../models/urban-incident.model';
import { UrbanIncidentService } from '../../../services/urban-incident.service';
import { UiIcon } from '../../../components/ui-icon/ui-icon';
import { MiniMap } from '../../../components/mini-map/mini-map';

/** Citizen page (sidebar > Report Incident): description, photos and pinned location. */
@Component({
  selector: 'app-citizen-report',
  imports: [FormsModule, UiIcon, MiniMap],
  templateUrl: './citizen-report.html',
  styleUrls: ['./citizen-report.css', '../../../shared/urban-shared.css']
})
export class CitizenReport {
  private readonly service = inject(UrbanIncidentService);
  private readonly router = inject(Router);

  readonly categories = INCIDENT_CATEGORIES;
  readonly submitting = signal(false);
  readonly error = signal<string | null>(null);

  title = '';
  description = '';
  category: string = INCIDENT_CATEGORIES[0];
  address = '';
  draftLat: number | null = 36.7992;
  draftLng: number | null = 10.1802;

  photoUrlInput = '';
  readonly photoUrls = signal<string[]>([]);
  readonly selectedFiles = signal<File[]>([]);
  readonly filePreviews = signal<string[]>([]);

  onPinPicked(pin: { lat: number; lng: number }): void {
    this.draftLat = pin.lat;
    this.draftLng = pin.lng;
  }

  addPhotoUrl(): void {
    const url = this.photoUrlInput.trim();
    if (!url) return;
    this.photoUrls.update(list => [...list, url]);
    this.photoUrlInput = '';
  }

  removePhotoUrl(index: number): void {
    this.photoUrls.update(list => list.filter((_, i) => i !== index));
  }

  onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = input.files ? [...input.files] : [];
    this.selectedFiles.set(files);
    const previews: string[] = [];
    files.forEach(file => {
      const reader = new FileReader();
      reader.onload = () => {
        previews.push(String(reader.result));
        this.filePreviews.set([...previews]);
      };
      reader.readAsDataURL(file);
    });
    if (!files.length) this.filePreviews.set([]);
  }

  submit(): void {
    if (!this.title.trim() || !this.description.trim()) {
      this.error.set('Please give a title and a description for your report.');
      return;
    }
    if (this.draftLat === null || this.draftLng === null) {
      this.error.set('Please pin the location by clicking the city map.');
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.service.createIncident({
      title: this.title.trim(),
      description: this.description.trim(),
      category: this.category,
      latitude: this.draftLat,
      longitude: this.draftLng,
      address: this.address.trim(),
      citizenId: this.service.citizenId,
      citizenName: DEMO_CITIZEN_NAME,
      photoUrls: this.photoUrls()
    }).pipe(
      switchMap(incident => {
        const files = this.selectedFiles();
        if (!files.length) return of(incident);
        return this.service.uploadIncidentPhotos(incident.id, files);
      })
    ).subscribe({
      next: incident => this.router.navigate(['/urban-incident/citizen/track', incident.id]),
      error: err => {
        this.error.set(UrbanIncidentService.errorMessage(err));
        this.submitting.set(false);
      }
    });
  }
}
