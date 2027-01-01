import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../auth';
import { routes } from '../../app.routes';
import { validateSlot, AvailabilitySlotResponse } from './models/slot.model';

describe('Facility availability', () => {
  const url = '/smart-places/manage/facilities/7/slots';
  const base = '/api/smartPlaces/slots';
  const place = { id: 7, name: 'Library', type: 'LIBRARY', status: 'ACTIVE' };
  const slot: AvailabilitySlotResponse = {
    id: 1,
    facilityId: 7,
    facilityName: place.name,
    status: 'AVAILABLE',
    startTime: '2099-04-01T10:00:00',
    endTime: '2099-04-01T11:00:00',
    maxReservations: 3,
  };
  const later: AvailabilitySlotResponse = {
    ...slot,
    id: 2,
    startTime: '2099-04-02T10:00:00',
    endTime: '2099-04-02T11:00:00',
  };
  let http: HttpTestingController;
  let auth: AuthService;
  let h: RouterTestingHarness;
  let root: HTMLElement;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
    auth.username.set('staff');
    auth.roles.set(['MUNICIPAL_AGENT']);
  });
  afterEach(() => http.verify());
  async function open(slots: AvailabilitySlotResponse[] = [slot], status = 'ACTIVE') {
    h = await RouterTestingHarness.create(url);
    http.expectOne('/api/smartPlaces/facilities/7').flush({ ...place, status });
    http.expectOne(base + '/facility/7').flush(slots);
    await h.fixture.whenStable();
    h.detectChanges();
    root = h.routeNativeElement!;
  }
  function click(text: string) {
    const btn = Array.from(root.querySelectorAll('button')).find(
      (b) => b.textContent.trim() === text,
    );
    expect(btn).toBeTruthy();
    btn!.click();
    h.detectChanges();
  }
  function enter(selector: string, value: string) {
    const field = root.querySelector<HTMLInputElement>(selector)!;
    field.value = value;
    field.dispatchEvent(new Event(field.tagName === 'SELECT' ? 'change' : 'input'));
    h.detectChanges();
  }
  it('guards the management URL', async () => {
    auth.roles.set(['CITIZEN']);
    await RouterTestingHarness.create(url);
    expect(TestBed.inject(Router).url).toBe('/citizen');
  });
  it('hides creation on inactive facilities and protects booked slots', async () => {
    await open([{ ...slot, status: 'BOOKED' }], 'CLOSED');
    expect(root.textContent).not.toContain('Add slot');
    expect(root.textContent).toContain('Managed automatically');
    expect(root.querySelector('sp-slot-card button')).toBeNull();
  });
  it('filters by both start date and status', async () => {
    await open([slot, { ...later, status: 'BLOCKED' }]);
    enter('input[type=date]', '2099-04-02');
    expect(root.querySelectorAll('sp-slot-card')).toHaveLength(1);
    enter('select', 'AVAILABLE');
    expect(root.querySelectorAll('sp-slot-card')).toHaveLength(0);
    click('All dates');
    expect(root.querySelectorAll('sp-slot-card')).toHaveLength(1);
  });
  it('rejects past, reversed, fractional and overlapping intervals but accepts adjacent ones', () => {
    expect(validateSlot({ ...slot, startTime: '2001-01-01T00:00' }, [])).toContain('future');
    expect(validateSlot({ ...slot, endTime: slot.startTime }, [])).toContain('after');
    expect(validateSlot({ ...slot, maxReservations: 1.5 }, [])).toContain('whole');
    expect(validateSlot(slot, [{ ...slot, status: 'BLOCKED' }])).toContain('overlaps');
    expect(
      validateSlot({ ...slot, startTime: slot.endTime, endTime: later.startTime }, [slot]),
    ).toBe('');
  });
  it('posts local times and explains activity conflicts without clearing the form', async () => {
    auth.roles.set(['ADMIN']);
    await open();
    click('+ Add slot');
    await h.fixture.whenStable();
    enter('[name=startTime]', '2099-04-01T10:30');
    enter('[name=endTime]', '2099-04-01T12:00');
    enter('[name=maxReservations]', '4');
    click('Create slot');
    expect(root.textContent).toContain('overlaps');
    http.expectNone(base);
    enter('[name=startTime]', '2099-04-01T11:00');
    click('Create slot');
    const req = http.expectOne({ url: base, method: 'POST' });
    expect(req.request.body).toEqual({
      facilityId: 7,
      startTime: '2099-04-01T11:00',
      endTime: '2099-04-01T12:00',
      maxReservations: 4,
    });
    req.flush(
      { message: 'Slot overlaps an existing activity' },
      { status: 409, statusText: 'Conflict' },
    );
    h.detectChanges();
    expect(root.textContent).toContain('community activity');
    click('Create slot');
    http.expectOne(base).flush({ ...slot, ...req.request.body, id: 3 });
    h.detectChanges();
    expect(root.querySelectorAll('sp-slot-card')).toHaveLength(2);
  });
  it('confirms block, unblock and deletion, preserving a slot on conflicts', async () => {
    await open();
    const dialog = root.querySelector('dialog')!;
    // jsdom has no native modal methods.
    dialog.showModal = () => (dialog.open = true);
    dialog.close = () => (dialog.open = false);
    click('Block');
    click('Cancel');
    http.expectNone((r) => r.method === 'PATCH');
    click('Block');
    click('Confirm block');
    http
      .expectOne({ method: 'PATCH', url: base + '/1/status?status=BLOCKED' })
      .flush({ ...slot, status: 'BLOCKED' });
    h.detectChanges();
    click('Unblock');
    click('Confirm unblock');
    http.expectOne({ method: 'PATCH', url: base + '/1/status?status=AVAILABLE' }).flush(slot);
    h.detectChanges();
    click('Delete');
    click('Confirm delete');
    http.expectOne(base + '/1').flush(null, { status: 409, statusText: 'Conflict' });
    h.detectChanges();
    expect(root.textContent).toContain('reservation history');
    expect(root.querySelector('sp-slot-card')).toBeTruthy();
    click('Cancel');
    click('Delete');
    click('Confirm delete');
    http
      .expectOne({ method: 'DELETE', url: base + '/1' })
      .flush(null, { status: 204, statusText: 'No Content' });
    h.detectChanges();
    expect(root.textContent).toContain('No slots');
  });
  it('offers date selection without management controls on citizen details', async () => {
    auth.roles.set(['CITIZEN']);
    h = await RouterTestingHarness.create('/smart-places/facilities/7');
    http.expectOne('/api/smartPlaces/facilities/7').flush(place);
    await Promise.resolve();
    h.detectChanges();
    http.expectOne('/api/smartPlaces/reviews/facility/7').flush([]);
    http.expectOne('/api/smartPlaces/reviews/facility/7?eligibility=true')
      .flush({ eligible: false, alreadyReviewed: false, reviewId: null, reason: 'No usage yet.' });
    await h.fixture.whenStable();
    h.detectChanges();
    http.expectOne(base + '/facility/7/available').flush([later, slot]);
    h.detectChanges();
    root = h.routeNativeElement!;
    expect(root.querySelectorAll('sp-slot-card')).toHaveLength(2);
    enter('input[type=date]', '2099-04-01');
    expect(root.querySelectorAll('sp-slot-card')).toHaveLength(1);
    expect(root.querySelector('sp-slot-card button')).toBeNull();
  });
});
