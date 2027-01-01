import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { ReviewService } from './services/review.service';
import { FacilityRating } from './components/facility-rating/facility-rating';
import { FacilityReviews } from './components/facility-reviews/facility-reviews';
import { FacilityReviewResponse, RatingResponse } from './models/review.model';
describe('Facility reviews', () => {
  let http: HttpTestingController;
  let api: ReviewService;
  const url = '/api/smartPlaces/reviews/facility/7';
  const summary: RatingResponse = { facilityId: 7, averageRating: 4.5, totalReviews: 2 };
  const first: FacilityReviewResponse = {
    id: 1,
    facilityId: 7,
    facilityName: 'Library',
    citizenId: 'sensitive-user-id',
    createdAt: '2025-01-01T09:00:00',
    updatedAt: '2026-02-01T09:00:00',
    rating: 5,
    comment: 'First review',
  };
  const rows: FacilityReviewResponse[] = [
    first,
    { ...first, id: 2, createdAt: '2025-01-03T10:00:00', rating: 2, comment: 'Latest review' },
    { ...first, id: 3, createdAt: '2025-01-02T11:00:00', rating: 5, comment: null },
  ];
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    api = TestBed.inject(ReviewService);
  });
  afterEach(() => http.verify());

  it('shares in-flight and completed rating requests until refreshed', () => {
    const values: RatingResponse[] = [];
    const read = () => api.average(7).subscribe((v) => values.push(v));
    read();
    read();
    http.expectOne({ url: url + '/average', method: 'GET' }).flush(summary);
    read();
    expect(values).toEqual([summary, summary, summary]);
    http.expectNone(url + '/average');
    api.clearRatings();
    read();
    http.expectOne(url + '/average').flush({ ...summary, averageRating: 4 });
    expect(values[3].averageRating).toBe(4);
  });
  it('renders fractional card ratings and recovers after a failed request', async () => {
    const f = TestBed.createComponent(FacilityRating);
    f.componentRef.setInput('facilityId', 7);
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('Loading rating');
    http.expectOne(url + '/average').flush(null, { status: 503, statusText: 'Unavailable' });
    await f.whenStable();
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('Rating unavailable');
    f.nativeElement.querySelector('button').click();
    f.detectChanges();
    http.expectOne(url + '/average').flush(summary);
    await f.whenStable();
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('4.5');
    expect(f.nativeElement.textContent).toContain('2 reviews');
    expect(f.nativeElement.querySelector('[role=img]').getAttribute('aria-label')).toContain(
      '4.5 out of 5',
    );
  });
  it('does not present a null average as a zero rating', async () => {
    const f = TestBed.createComponent(FacilityRating);
    f.componentRef.setInput('facilityId', 7);
    f.detectChanges();
    http.expectOne(url + '/average').flush({ facilityId: 7, averageRating: null, totalReviews: 0 });
    await f.whenStable();
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('No reviews yet');
    expect(f.nativeElement.querySelector('sp-star-rating')).toBeNull();
  });
  it('projects only public fields and reuses the detail summary for returning cards', () => {
    api.byFacility(7).subscribe((data) => {
      expect(data.rows[0]).toEqual({
        id: 1,
        rating: 5,
        comment: first.comment,
        createdAt: first.createdAt,
      });
      expect(data.summary).toEqual({ facilityId: 7, averageRating: 4, totalReviews: 3 });
    });
    http.expectOne({ method: 'GET', url }).flush(rows);
    api.average(7).subscribe((s) => expect(s.averageRating).toBe(4));
    http.expectNone(url + '/average');
  });
  it('sorts by publication date or rating and keeps distribution and count unfiltered', async () => {
    const f = TestBed.createComponent(FacilityReviews);
    f.componentRef.setInput('facilityId', 7);
    f.detectChanges();
    http.expectOne(url).flush(rows);
    await f.whenStable();
    f.detectChanges();
    const root = f.nativeElement as HTMLElement;
    const cards = () =>
      Array.from(root.querySelectorAll('sp-review-card p'), (e) => e.textContent.trim());
    const distribution = () => Array.from(root.querySelectorAll('progress'), (e) => e.value);
    expect(distribution()).toEqual([2, 0, 0, 1, 0]);
    expect(root.innerHTML).not.toContain(first.citizenId);
    expect(root.querySelector('time')!.dateTime).toBe(rows[1].createdAt);
    expect(cards()).toEqual(['Latest review', 'Rating only', 'First review']);
    const [stars, sort] = Array.from(root.querySelectorAll('select'));
    function change(sel: HTMLSelectElement, value: string) {
      sel.value = value;
      sel.dispatchEvent(new Event('change'));
      f.detectChanges();
    }
    change(sort, 'oldest');
    expect(cards()[0]).toBe('First review');
    change(sort, 'highest');
    expect(cards()).toEqual(['Rating only', 'First review', 'Latest review']);
    change(sort, 'lowest');
    expect(cards()[0]).toBe('Latest review');
    change(stars, stars.options[1].value);
    expect(cards()).toHaveLength(2);
    change(stars, stars.options[2].value);
    expect(cards()).toHaveLength(0);
    expect(root.textContent).toContain('No reviews match');
    expect(distribution()).toEqual([2, 0, 0, 1, 0]);
    expect(root.querySelector('sp-rating-summary')!.textContent).toContain('3 reviews');
    root.querySelector('sp-review-list button')!.dispatchEvent(new Event('click'));
    f.detectChanges();
    expect(cards()).toHaveLength(3);
  });
  it('retries a failed list and displays an empty facility without a chart', async () => {
    const f = TestBed.createComponent(FacilityReviews);
    f.componentRef.setInput('facilityId', 7);
    f.detectChanges();
    http.expectOne(url).flush(null, { status: 500, statusText: 'Error' });
    await f.whenStable();
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('Could not load facility reviews');
    f.nativeElement.querySelector('button').click();
    f.detectChanges();
    http.expectOne(url).flush([]);
    await f.whenStable();
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('No reviews yet');
    expect(f.nativeElement.querySelector('progress')).toBeNull();
  });
});
