import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { LoadState } from '../../components/load-state/load-state';
import { ReviewCard } from '../../components/review-card/review-card';
import { ReviewChange, ReviewEditor } from '../../components/review-editor/review-editor';
import { ReviewService, reviewError } from '../../services/review.service';
import { StarRating, starLevels } from '../../models/review.model';

@Component({
  selector: 'sp-my-reviews',
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink, ReviewCard, ReviewEditor, LoadState],
  templateUrl: './my-reviews.html',
  styleUrl: './my-reviews.css',
})
export class MyReviews {
  private api = inject(ReviewService);
  history = rxResource({ stream: () => this.api.mine() });
  stars = starLevels;
  rating = signal<StarRating | null>(null);
  query = signal('');
  ascending = signal(false);
  feedback = signal<ReviewChange | null>(null);
  visible = computed(() => {
    if (!this.history.hasValue()) return [];
    const term = this.query().trim().toLowerCase();
    const order = this.ascending() ? 1 : -1;
    return this.history.value()
      .filter(r => (!this.rating() || r.rating === this.rating()) && r.facilityName.toLowerCase().includes(term))
      .sort((a, b) => order * (a.createdAt.localeCompare(b.createdAt) || a.id - b.id));
  });
  errorMessage() {
    return reviewError(this.history.error() as HttpErrorResponse);
  }
  refresh(result: ReviewChange | null = null) {
    this.feedback.set(result);
    this.history.reload();
  }
}
