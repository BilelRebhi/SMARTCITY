import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../auth';
import { routes } from '../../app.routes';
import { FacilityReservationResponse } from './models/reservation.model';

describe('Citizen facility reservations', () => {
  const base = '/api/smartPlaces/reservations';
  const mine = base + '/citizen/user-42';
  const page = '/smart-places/my-reservations';
  const times = '/api/smartPlaces/slots/facility/7/available';
  const slot = {
    id: 20, facilityId: 7, facilityName: 'Library', status: 'AVAILABLE', maxReservations: 2,
    startTime: '2099-03-01T09:00:00', endTime: '2099-03-01T10:00:00',
  };
  const row: FacilityReservationResponse = {
    id: 10, citizenId: 'user-42', facilityId: 7, facilityName: 'Library', slotId: 20,
    startTime: slot.startTime, endTime: slot.endTime, numberOfParticipants: 3, status: 'PENDING',
    createdAt: '2026-10-01T10:00:00', reservationDate: '2026-10-01T10:00:00',
    cancellationReason: null, rejectionReason: null, cancelledAt: null,
  };
  let http: HttpTestingController;
  let h: RouterTestingHarness;
  let root: HTMLElement;
  const modal = Object.getOwnPropertyDescriptor(HTMLDialogElement.prototype, 'showModal');

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [
      provideRouter(routes, withComponentInputBinding()), provideHttpClient(), provideHttpClientTesting(),
    ] });
    http = TestBed.inject(HttpTestingController);
    const auth = TestBed.inject(AuthService);
    auth.roles.set(['CITIZEN']);
    auth.username.set('different-from-token-subject');
    Object.defineProperty(auth, 'subject', { value: 'user-42' });
    if (!modal) Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {
      configurable: true, value: function (this: HTMLDialogElement) { this.open = true; },
    });
  });
  afterEach(() => {
    if (!modal) Reflect.deleteProperty(HTMLDialogElement.prototype, 'showModal');
    http.verify();
  });

  async function open(path = page) {
    h = await RouterTestingHarness.create(path);
    root = h.routeNativeElement!;
    h.detectChanges();
  }
  function click(text: string) {
    const button = Array.from(root.querySelectorAll('button')).find(b => b.textContent.trim() === text);
    expect(button).toBeTruthy();
    button!.click();
    h.detectChanges();
  }
  function enter(selector: string, value: string) {
    const field = root.querySelector<HTMLInputElement>(selector)!;
    field.value = value;
    field.dispatchEvent(new Event(field.tagName === 'SELECT' ? 'change' : 'input'));
    h.detectChanges();
  }
  async function pickSlot() {
    await open('/smart-places/facilities/7');
    http.expectOne('/api/smartPlaces/facilities/7').flush({
      id: 7, name: 'Library', type: 'LIBRARY', status: 'ACTIVE', capacity: 8, address: 'Main',
    });
    await Promise.resolve();
    h.detectChanges();
    http.expectOne('/api/smartPlaces/reviews/facility/7').flush([]);
    http.expectOne('/api/smartPlaces/reviews/facility/7?eligibility=true')
      .flush({ eligible: false, alreadyReviewed: false, reviewId: null, reason: 'No usage yet.' });
    await h.fixture.whenStable();
    h.detectChanges();
    http.expectOne(times).flush([slot, { ...slot, id: 21, status: 'BLOCKED' },
      { ...slot, id: 22, startTime: '2001-01-01T10:00:00' }]);
    h.detectChanges();
    expect(root.querySelectorAll('sp-slot-card')).toHaveLength(1);
    click('Select');
    expect(root.textContent).toContain('PENDING');
  }
  it('validates participants, submits once without identity and reloads availability', async () => {
    await pickSlot();
    const submit = root.querySelector<HTMLButtonElement>('sp-available-times button[type=submit]')!;
    for (const value of ['', '0', '-2', '1.5', '9']) {
      enter('input[type=number]', value);
      expect(submit.disabled).toBe(true);
    }
    http.expectNone(base);
    enter('input[type=number]', '3');
    click('Request reservation');
    expect(submit.disabled).toBe(true);
    root.querySelector('sp-available-times form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    const request = http.expectOne({ method: 'POST', url: base });
    expect(request.request.body).toEqual({ slotId: 20, numberOfParticipants: 3 });
    request.flush(row, { status: 201, statusText: 'Created' });
    http.expectOne(times).flush([]);
    h.detectChanges();
    expect(root.textContent).toContain('#10 submitted');
    expect(root.textContent).toContain('No available times');
  });
  it.each([400, 401, 403, 404, 409])('reports booking failure %i', async status => {
    await pickSlot();
    click('Request reservation');
    http.expectOne(base).flush(null, { status, statusText: 'Failed' });
    if (status === 404 || status === 409) http.expectOne(times).flush([]);
    h.detectChanges();
    expect(root.querySelector('sp-available-times [role=alert]')).toBeTruthy();
    if (status === 409) {
      expect(root.textContent).toContain('Reservation conflict');
      expect(root.querySelector('sp-available-times form')).toBeNull();
    }
  });
  it('shows loading, retry and empty states without listing staff records', async () => {
    await open();
    expect(root.textContent).toContain('Loading your reservations');
    http.expectOne(mine).flush(null, { status: 500, statusText: 'Failed' });
    h.detectChanges();
    expect(root.textContent).toContain('Could not load');
    click('Retry');
    http.expectOne(mine).flush([]);
    h.detectChanges();
    expect(root.textContent).toContain('no reservations yet');
    http.expectNone(base);
  });
  it('filters by owner, searches, sorts, shows details and hides ineligible actions', async () => {
    await open();
    http.expectOne({ method: 'GET', url: mine }).flush([
      row, { ...row, id: 11, citizenId: 'other', facilityName: 'Private' },
      { ...row, id: 12, status: 'REJECTED', facilityName: 'Park',
        startTime: '2099-05-01T09:00:00', rejectionReason: 'Repairs' },
    ]);
    h.detectChanges();
    expect(root.textContent).not.toContain('Private');
    expect(root.querySelectorAll('sp-status-badge')).toHaveLength(2);
    expect(root.querySelectorAll('article button')).toHaveLength(1);
    expect(root.querySelector('article')!.textContent).toContain('Repairs');
    expect(root.querySelector('a[href*="/manage/"]')).toBeNull();
    click('Slot date: latest first');
    expect(root.querySelector('article')!.textContent).toContain('Library');
    enter('input[type=search]', 'park');
    expect(root.querySelectorAll('article')).toHaveLength(1);
    enter('select.status', 'PENDING');
    expect(root.textContent).toContain('No matching reservations');
  });
  it.each([200, 409])('confirms cancellation and refreshes after %i', async status => {
    await open();
    http.expectOne(mine).flush([{ ...row, status: 'APPROVED' }]);
    h.detectChanges();
    click('Cancel reservation');
    click('Confirm cancellation');
    http.expectNone(base + '/10/cancel');
    enter('textarea', '  Plans changed  ');
    click('Confirm cancellation');
    const req = http.expectOne({ method: 'PATCH', url: base + '/10/cancel' });
    expect(req.request.body).toEqual({ reason: 'Plans changed' });
    const updated = { ...row, status: 'CANCELLED', cancellationReason: 'Plans changed' };
    if (status === 409) req.flush(null, { status, statusText: 'Conflict' });
    else req.flush(updated);
    http.expectOne(mine).flush([updated]);
    h.detectChanges();
    expect(root.textContent).toContain(status === 409 ? 'Reservation conflict' : '#10 cancelled');
    expect(root.textContent).toContain('Plans changed');
    expect(root.querySelector('article button')).toBeNull();
  });
  it('guards personal history before loading data for a staff-only account', async () => {
    TestBed.inject(AuthService).roles.set(['MUNICIPAL_AGENT']);
    await RouterTestingHarness.create(page);
    expect(TestBed.inject(Router).url).not.toBe(page);
    http.expectNone(mine);
  });
});
