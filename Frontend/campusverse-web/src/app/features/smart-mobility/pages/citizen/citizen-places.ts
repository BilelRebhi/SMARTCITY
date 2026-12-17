import { CitizenPreferences } from './preferences';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MobilityService } from '../../services/mobility.service';
import { AccessiblePlace, AccessibilityFeedback, AccessibilityFeedbackRequest } from '../../models/mobility.model';

@Component({
  selector: 'app-citizen-places',
  imports: [FormsModule],
  templateUrl: './citizen-places.html',
  styleUrls: ['./citizen-places.css', '../../shared/mobility-shared.css']
})
export class CitizenPlaces implements OnInit {
  private readonly svc = inject(MobilityService);

  readonly places      = signal<AccessiblePlace[]>([]);
  readonly feedbacks   = signal<AccessibilityFeedback[]>([]);
  readonly loading     = signal(true);
  readonly error       = signal<string | null>(null);
  readonly success     = signal<string | null>(null);

  private prefs = inject(CitizenPreferences);
  saving = signal(false);
  reading = signal(false);
  private request = 0;
  query = '';
  filterType = '';
  selectedPlaceId: number | null = null;
  selectedPlaceName = '';
  showFeedbackForm = false;

  readonly TYPES = ['WHEELCHAIR', 'VISUAL', 'HEARING', 'COGNITIVE', 'GENERAL'];
  feedbackForm: AccessibilityFeedbackRequest = { comment: '', rating: 5, accessiblePlaceId: 0 };

  ngOnInit(): void {
    this.svc.getPlaces().subscribe({
      next: d => { this.places.set(d); this.loading.set(false); },
      error: err => { this.error.set(MobilityService.errorMessage(err)); this.loading.set(false); }
    });
  }

  filtered(): AccessiblePlace[] {
    return this.places().filter(p => (!this.filterType || p.accessibilityType === this.filterType)
      && p.name.toLowerCase().includes(this.query.trim().toLowerCase()));
  }

  selectPlace(place: AccessiblePlace): void {
    this.selectedPlaceId = place.id;
    this.selectedPlaceName = place.name;
    this.feedbackForm = { accessiblePlaceId: place.id, comment: '', rating: 5 };
    this.showFeedbackForm = false;
    this.feedbacks.set([]);
    this.error.set(null);
    this.loadReviews(place.id);
  }

  private loadReviews(id: number) {
    const request = ++this.request;
    this.reading.set(true);
    this.svc.getFeedbacks(id).subscribe({
      next: reviews => {
        if (request !== this.request) return;
        this.feedbacks.set(reviews);
        this.reading.set(false);
      },
      error: err => {
        if (request !== this.request) return;
        this.error.set(MobilityService.errorMessage(err));
        this.reading.set(false);
      }
    });
  }

  submitFeedback(): void {
    const form = this.feedbackForm;
    if (this.saving() || !form.comment.trim()) return;
    this.error.set(null);
    this.saving.set(true);
    this.svc.createFeedback({ ...form, comment: form.comment.trim() }).subscribe({
      next: saved => {
        this.saving.set(false);
        this.prefs.remember(saved.id);
        this.success.set('Review saved for ' + saved.accessiblePlaceName);
        setTimeout(() => this.success.set(null), 3000);
        if (this.selectedPlaceId !== saved.accessiblePlaceId) return;
        if (form === this.feedbackForm) {
          this.showFeedbackForm = false;
          this.feedbackForm = { accessiblePlaceId: saved.accessiblePlaceId, rating: 5, comment: '' };
        }
        this.loadReviews(saved.accessiblePlaceId);
      },
      error: err => {
        this.saving.set(false);
        this.error.set(MobilityService.errorMessage(err));
      }
    });
  }

  avgRating(): string {
    const f = this.feedbacks();
    if (!f.length) return '—';
    return (f.reduce((s, x) => s + x.rating, 0) / f.length).toFixed(1);
  }

  stars(r: number): string { return '★'.repeat(r) + '☆'.repeat(5 - r); }
  typeIcon(t: string): string {
    return ({ WHEELCHAIR:'♿', VISUAL:'👁️', HEARING:'👂', COGNITIVE:'🧠', GENERAL:'📍' } as any)[t] ?? '📍';
  }
}
