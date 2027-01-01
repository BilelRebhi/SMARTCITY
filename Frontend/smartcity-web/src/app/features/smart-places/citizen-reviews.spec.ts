import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../auth';
import { routes } from '../../app.routes';
import { FacilityReviews } from './components/facility-reviews/facility-reviews';
import { ReviewService } from './services/review.service';
import { FacilityReviewResponse, ReviewEligibility } from './models/review.model';

describe('Citizen facility reviews', () => {
  const base = '/api/smartPlaces/reviews';
  const list = base + '/facility/7';
  const access = list + '?eligibility=true';
  const page = '/smart-places/my-reviews';
  const mine = base + '/citizen/alice';
  const allowed: ReviewEligibility = { eligible: true, alreadyReviewed: false, reviewId: null, reason: null };
  const existing = { ...allowed, eligible: false, alreadyReviewed: true, reviewId: 12 };
  const review: FacilityReviewResponse = {
    id: 12, facilityId: 7, facilityName: 'Library', rating: 4, comment: 'Quiet',
    createdAt: '2026-03-01T10:00:00', updatedAt: '2026-03-01T11:00:00',
  };
  let http: HttpTestingController;
  let auth: AuthService;
  let f: ComponentFixture<FacilityReviews>;
  let root: HTMLElement;
  const modal = Object.getOwnPropertyDescriptor(HTMLDialogElement.prototype, 'showModal');

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes, withComponentInputBinding()), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
    auth.username.set('account');
    auth.roles.set(['CITIZEN']);
    Object.defineProperty(auth, 'subject', { value: 'alice' });
    if (!modal) Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {
      configurable: true, value: function (this: HTMLDialogElement) { this.open = true; },
    });
  });
  afterEach(() => {
    if (!modal) Reflect.deleteProperty(HTMLDialogElement.prototype, 'showModal');
    http.verify();
  });

  async function load(policy: ReviewEligibility = allowed, rows: FacilityReviewResponse[] = []) {
    f.detectChanges();
    TestBed.tick();
    http.expectOne(list).flush(rows);
    http.expectOne(access).flush(policy);
    await f.whenStable();
    f.detectChanges();
  }
  async function open(policy = allowed, rows: FacilityReviewResponse[] = []) {
    f = TestBed.createComponent(FacilityReviews);
    f.componentRef.setInput('facilityId', 7);
    root = f.nativeElement;
    await load(policy, rows);
  }
  function button(text: string) {
    return Array.from(root.querySelectorAll('button')).find(b => b.textContent.trim() === text)!;
  }
  function click(text: string) {
    button(text).click();
    f.detectChanges();
  }
  function rate(n: number) {
    root.querySelectorAll<HTMLButtonElement>('sp-review-editor .picker button')[n - 1].click();
    f.detectChanges();
  }
  function comment(value: string) {
    const field = root.querySelector('textarea')!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
    f.detectChanges();
  }

  it('explains missing usage and fails closed when the eligibility request fails', async () => {
    await open({ ...allowed, eligible: false, reason: 'Complete a reservation first.' });
    expect(root.textContent).toContain('Complete a reservation first.');
    expect(root.querySelector('form')).toBeNull();
    f.componentInstance.refresh();
    f.detectChanges();
    TestBed.tick();
    http.expectOne(list).flush([]);
    http.expectOne(access).flush(null, { status: 401, statusText: 'Unauthorized' });
    await f.whenStable();
    f.detectChanges();
    expect(root.textContent).toContain('sign in again');
    expect(root.querySelector('form')).toBeNull();
  });

  it('validates stars and comments, sends one anonymous-input POST and refreshes all aggregates', async () => {
    await open();
    expect(button('Submit review').disabled).toBe(true);
    rate(4);
    expect(root.querySelector('[aria-pressed=true]')?.getAttribute('aria-label')).toBe('4 stars');
    comment('x'.repeat(2001));
    expect(button('Submit review').disabled).toBe(true);
    comment('  Quiet  ');
    click('Submit review');
    expect(button('Saving...').disabled).toBe(true);
    root.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    const post = http.expectOne({ method: 'POST', url: base });
    expect(post.request.body).toEqual({ facilityId: 7, rating: 4, comment: 'Quiet' });
    post.flush({ ...review, citizenId: 'alice' }, { status: 201, statusText: 'Created' });
    await load(existing, [review]);
    expect(root.textContent).toContain('Review published');
    expect(root.textContent).toContain('1 review');
    expect(root.querySelectorAll('progress')[1].value).toBe(1);
    expect(root.querySelector('sp-rating-summary')!.textContent).toContain('4');
    expect(root.textContent).not.toContain('alice');
    expect(button('Edit review')).toBeTruthy();
  });

  it('edits the personal review and requires explicit deletion confirmation', async () => {
    await open(existing, [review]);
    click('Edit review');
    await f.whenStable();
    f.detectChanges();
    expect(root.querySelector('textarea')!.value).toBe('Quiet');
    rate(5);
    click('Save review');
    const put = http.expectOne({ method: 'PUT', url: base + '/12' });
    expect(put.request.body).toEqual({ rating: 5, comment: 'Quiet' });
    put.flush({ ...review, rating: 5 });
    await load(existing, [{ ...review, rating: 5 }]);
    expect(root.querySelector('progress')!.value).toBe(1);
    expect(root.querySelector('sp-rating-summary')!.textContent).toContain('5');
    click('Delete review');
    click('Go back');
    http.expectNone(req => req.method === 'DELETE');
    click('Delete review');
    click('Confirm deletion');
    http.expectOne({ method: 'DELETE', url: base + '/12' }).flush(null, { status: 204, statusText: 'No Content' });
    await load();
    expect(root.textContent).toContain('Review deleted');
    expect(root.textContent).toContain('No reviews yet');
    expect(root.querySelector('progress')).toBeNull();
    expect(button('Submit review')).toBeTruthy();
  });

  it.each([0, 400, 401, 403, 404, 409, 500])('handles write failure %i without automatic replay', async status => {
    await open();
    rate(3);
    click('Submit review');
    const req = http.expectOne(base);
    if (status === 0) req.error(new ProgressEvent('error'));
    else req.flush(null, { status, statusText: 'Failed' });
    if ([403, 404, 409].includes(status)) await load(existing, [review]);
    f.detectChanges();
    expect(root.querySelector('[role=alert]')).toBeTruthy();
    http.expectNone(req => req.method === 'POST');
  });

  it('does not restore stale rating cache entries after an update', () => {
    const api = TestBed.inject(ReviewService);
    api.byFacility(7).subscribe();
    const stale = http.expectOne(list);
    api.update(7, 12, { rating: 5, comment: null }).subscribe();
    http.expectOne(base + '/12').flush({ ...review, rating: 5 });
    stale.flush([review]);
    api.average(7).subscribe(s => expect(s.averageRating).toBe(5));
    http.expectOne(list + '/average').flush({ facilityId: 7, averageRating: 5, totalReviews: 1 });
  });

  it('lists only owned reviews, filters, sorts and links to the facility', async () => {
    const h = await RouterTestingHarness.create(page);
    root = h.routeNativeElement!;
    http.expectOne(mine).flush([
      { ...review, citizenId: 'alice' },
      { ...review, citizenId: 'alice', id: 13, facilityName: 'Park', rating: 2, createdAt: '2025-01-01T09:00:00' },
      { ...review, citizenId: 'bob', id: 14, facilityName: 'Private' },
    ]);
    await h.fixture.whenStable();
    h.detectChanges();
    expect(root.querySelectorAll('sp-review-card')).toHaveLength(2);
    expect(root.textContent).not.toContain('Private');
    expect(root.querySelector('a[href="/smart-places/facilities/7"]')).toBeTruthy();
    button('Created: newest first').click();
    h.detectChanges();
    expect(root.querySelector('h2')!.textContent).toContain('Park');
    const field = root.querySelector('input')!;
    field.value = 'library';
    field.dispatchEvent(new Event('input'));
    h.detectChanges();
    expect(root.querySelectorAll('sp-review-card')).toHaveLength(1);
    const filter = root.querySelector('select')!;
    filter.value = filter.options[1].value;
    filter.dispatchEvent(new Event('change'));
    h.detectChanges();
    expect(root.textContent).toContain('No matching reviews');
  });

  it('blocks staff-only accounts before fetching personal data', async () => {
    auth.roles.set(['MUNICIPAL_AGENT']);
    await RouterTestingHarness.create(page);
    expect(TestBed.inject(Router).url).not.toBe(page);
    http.expectNone(mine);
  });
});
