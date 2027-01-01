import { Component, DestroyRef, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { PublicReview, starLevels } from '../../models/review.model';
import { ReviewService, reviewError } from '../../services/review.service';
import { StarRating } from '../star-rating/star-rating';
import { ReasonDialog } from '../reason-dialog/reason-dialog';

export interface ReviewChange {
  message: string;
  error: boolean;
}

@Component({
  standalone: true,
  selector: 'sp-review-editor',
  imports: [FormsModule, StarRating, ReasonDialog],
  templateUrl: './review-editor.html',
  styleUrl: './review-editor.css',
})
export class ReviewEditor {
  facilityId = input.required<number>();
  review = input<PublicReview>();
  changed = output<ReviewChange>();
  private api = inject(ReviewService);
  private destroy = inject(DestroyRef);
  editing = signal(false);
  deleting = signal(false);
  busy = signal(false);
  error = signal('');
  rating = 0;
  comment = '';

  edit() {
    this.rating = this.review()?.rating ?? 0;
    this.comment = this.review()?.comment ?? '';
    this.error.set('');
    this.editing.set(true);
  }

  save() {
    const rating = starLevels.find(level => level === this.rating);
    if (this.busy() || !rating || this.comment.length > 2000) return;
    const body = { rating, comment: this.comment.trim() || null };
    const existing = this.review();
    this.write(existing ? this.api.update(this.facilityId(), existing.id, body)
      : this.api.create(this.facilityId(), body), existing ? 'Review updated.' : 'Review published.');
  }

  remove() {
    const row = this.review();
    if (!this.busy() && row && this.deleting()) {
      this.write(this.api.remove(this.facilityId(), row.id), 'Review deleted.');
    }
  }

  private write(request: Observable<unknown>, message: string) {
    this.error.set('');
    this.busy.set(true);
    request.pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: () => {
        this.busy.set(false);
        this.deleting.set(false);
        this.editing.set(false);
        this.changed.emit({ message, error: false });
      },
      error: e => {
        this.busy.set(false);
        this.deleting.set(false);
        const message = reviewError(e);
        if ([403, 404, 409].includes(e.status)) {
          this.changed.emit({ message, error: true });
        } else {
          this.error.set(message);
        }
      },
    });
  }
}
