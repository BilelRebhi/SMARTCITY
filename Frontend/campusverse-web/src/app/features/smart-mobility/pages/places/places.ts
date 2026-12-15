import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MobilityService } from '../../services/mobility.service';
import { AccessiblePlace, AccessiblePlaceRequest, AccessibilityFeedback, AccessibilityFeedbackRequest } from '../../models/mobility.model';

@Component({
  selector: 'app-places',
  imports: [FormsModule],
  templateUrl: './places.html',
  styleUrl: './places.css'
})
export class Places implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly places = signal<AccessiblePlace[]>([]);
  readonly feedbacks = signal<AccessibilityFeedback[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  filterType = '';
  showPlaceForm = false;
  showFeedbackForm = false;
  editingId: number | null = null;
  selectedPlaceId: number | null = null;

  readonly TYPES = ['WHEELCHAIR', 'VISUAL', 'HEARING', 'COGNITIVE', 'GENERAL'];

  placeForm: AccessiblePlaceRequest = { name: '', accessibilityType: 'GENERAL' };
  feedbackForm: AccessibilityFeedbackRequest = { comment: '', rating: 5, accessiblePlaceId: 0 };

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.svc.getPlaces(this.filterType || undefined).subscribe({
      next: data => { this.places.set(data); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  openCreate(): void {
    this.editingId = null;
    this.placeForm = { name: '', accessibilityType: 'GENERAL' };
    this.showPlaceForm = true;
  }

  openEdit(p: AccessiblePlace): void {
    this.editingId = p.id;
    this.placeForm = { name: p.name, accessibilityType: p.accessibilityType };
    this.showPlaceForm = true;
  }

  savePlace(): void {
    const obs = this.editingId
      ? this.svc.updatePlace(this.editingId, this.placeForm)
      : this.svc.createPlace(this.placeForm);
    obs.subscribe({
      next: () => { this.showPlaceForm = false; this.success.set('Saved.'); setTimeout(() => this.success.set(null), 3000); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  deletePlace(id: number): void {
    if (!confirm('Delete this place?')) return;
    this.svc.deletePlace(id).subscribe({
      next: () => { this.success.set('Deleted.'); setTimeout(() => this.success.set(null), 3000); this.load(); },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  viewFeedbacks(place: AccessiblePlace): void {
    this.selectedPlaceId = place.id;
    this.svc.getFeedbacks(place.id).subscribe({ next: f => this.feedbacks.set(f) });
  }

  openFeedbackForm(placeId: number): void {
    this.feedbackForm = { comment: '', rating: 5, accessiblePlaceId: placeId };
    this.showFeedbackForm = true;
  }

  saveFeedback(): void {
    this.svc.createFeedback(this.feedbackForm).subscribe({
      next: () => {
        this.showFeedbackForm = false;
        this.success.set('Feedback submitted.');
        setTimeout(() => this.success.set(null), 3000);
        this.svc.getFeedbacks(this.feedbackForm.accessiblePlaceId).subscribe({ next: f => this.feedbacks.set(f) });
      },
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  deleteFeedback(id: number): void {
    if (!confirm('Delete feedback?')) return;
    this.svc.deleteFeedback(id).subscribe({
      next: () => this.svc.getFeedbacks(this.selectedPlaceId!).subscribe({ next: f => this.feedbacks.set(f) }),
      error: err => this.error.set(MobilityService.errorMessage(err))
    });
  }

  stars(rating: number): string { return '★'.repeat(rating) + '☆'.repeat(5 - rating); }
}
