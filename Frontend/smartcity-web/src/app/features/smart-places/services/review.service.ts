import { inject, Injectable } from '@angular/core';
import { AuthService } from '../../../auth';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { map, Observable, of, shareReplay, tap, throwError } from 'rxjs';
import {
  FacilityReviewResponse,
  PublicReview,
  ReviewEligibility,
  ReviewInput,
  RatingResponse,
  reviewSummary,
} from '../models/review.model';

@Injectable({ providedIn: 'root' })
export class ReviewService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly root = '/api/smartPlaces/reviews';
  private readonly base = this.root + '/facility/';
  private revision = 0;

  eligibility(id: number) {
    return this.http.get<ReviewEligibility>(this.base + id, { params: { eligibility: true } });
  }

  mine(): Observable<FacilityReviewResponse[]> {
    const subject = this.auth.subject;
    if (!subject || subject === '.' || subject === '..') {
      return throwError(() => new HttpErrorResponse({ status: 401 }));
    }
    return this.http.get<FacilityReviewResponse[]>(this.root + '/citizen/' + encodeURIComponent(subject))
      .pipe(map(rows => rows.filter(r => r.citizenId === subject && this.auth.subject === subject)));
  }

  create(facilityId: number, { rating, comment }: ReviewInput) {
    return this.http.post<FacilityReviewResponse>(this.root, { facilityId, rating, comment })
      .pipe(tap(() => this.invalidate(facilityId)));
  }

  update(facilityId: number, id: number, { rating, comment }: ReviewInput) {
    return this.http.put<FacilityReviewResponse>(this.root + '/' + id, { rating, comment })
      .pipe(tap(() => this.invalidate(facilityId)));
  }

  remove(facilityId: number, id: number) {
    return this.http.delete<void>(this.root + '/' + id).pipe(tap(() => this.invalidate(facilityId)));
  }

  private invalidate(id: number) {
    this.revision++;
    this.ratings.delete(id);
  }

  private readonly ratings = new Map<
    number,
    { expires: number; result: Observable<RatingResponse> }
  >();

  // Keep only anonymous aggregates across filtering and catalogue navigation.
  private remember(id: number, result: Observable<RatingResponse>) {
    this.ratings.delete(id);
    this.ratings.set(id, { expires: Date.now() + 60_000, result });
    if (this.ratings.size > 250) this.ratings.delete(this.ratings.keys().next().value!);
  }

  clearRatings() {
    this.revision++;
    this.ratings.clear();
  }

  average(id: number) {
    const cached = this.ratings.get(id);
    if (cached && cached.expires > Date.now()) return cached.result;
    const result = this.http
      .get<RatingResponse>(this.base + id + '/average')
      .pipe(shareReplay({ bufferSize: 1, refCount: false }));
    this.remember(id, result);
    return result;
  }

  byFacility(id: number) {
    const revision = this.revision;
    return this.http.get<FacilityReviewResponse[]>(this.base + id).pipe(
      map((rows) =>
        rows.map(({ id, rating, comment, createdAt }): PublicReview => ({
          id,
          rating,
          comment,
          createdAt,
        })),
      ),
      map((rows) => ({ rows, summary: reviewSummary(id, rows) })),
      tap(({ summary }) => {
        if (revision === this.revision) this.remember(id, of(summary));
      }),
    );
  }
}

export function reviewError(e: HttpErrorResponse) {
  switch (e.status) {
    case 0: return 'Connection lost. Check My reviews before trying again.';
    case 400: return 'Choose 1 to 5 stars and keep your comment within 2,000 characters.';
    case 401: return 'Please sign in again to manage your reviews.';
    case 403: return 'You cannot perform this review action. Check your eligibility and account.';
    case 404: return 'The facility or review is no longer available.';
    case 409: return 'A review already exists or has changed. Check your latest reviews.';
    default: return 'Could not complete the request. Please try again.';
  }
}
