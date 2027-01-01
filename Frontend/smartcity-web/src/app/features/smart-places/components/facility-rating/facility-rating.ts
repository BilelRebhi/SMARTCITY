import { Component, input, inject, signal, ElementRef, DestroyRef } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { ReviewService } from '../../services/review.service';
import { RatingSummary } from '../rating-summary/rating-summary';
@Component({
  selector: 'sp-facility-rating',
  standalone: true,
  imports: [RatingSummary],
  templateUrl: './facility-rating.html',
  styleUrl: './facility-rating.css',
})
export class FacilityRating {
  facilityId = input.required<number>();
  private api = inject(ReviewService);
  private visible = signal(typeof IntersectionObserver === 'undefined');
  rating = rxResource({
    params: () => (this.visible() ? this.facilityId() : undefined),
    stream: ({ params }) => this.api.average(params),
  });
  constructor() {
    if (this.visible()) return;
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          this.visible.set(true);
          observer.disconnect();
        }
      },
      { rootMargin: '250px' },
    );
    observer.observe(inject(ElementRef).nativeElement);
    inject(DestroyRef).onDestroy(() => observer.disconnect());
  }
}
