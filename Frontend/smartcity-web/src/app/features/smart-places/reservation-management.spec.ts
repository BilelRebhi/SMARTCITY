import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../auth';
import { routes } from '../../app.routes';
import {
  eligibleActions,
  FacilityReservationResponse,
  ReservationStatus,
} from './models/reservation.model';

describe('Staff reservation management', () => {
  const url = '/smart-places/manage/reservations';
  const base = '/api/smartPlaces/reservations';
  const startTime = '2099-05-03T10:00:00',
    endTime = '2099-05-03T12:00:00';
  const pending: FacilityReservationResponse = {
    id: 54,
    citizenId: 'private-subject',
    slotId: 15,
    facilityId: 7,
    facilityName: 'Library',
    status: 'PENDING',
    startTime,
    endTime,
    reservationDate: startTime,
    createdAt: '2026-04-06T09:00:00',
    numberOfParticipants: 4,
    rejectionReason: null,
    cancellationReason: null,
    cancelledAt: null,
  };
  const past = {
    ...pending,
    startTime: '2001-05-03T10:00:00',
    endTime: '2001-05-03T12:00:00',
    status: 'APPROVED' as const,
  };
  let http: HttpTestingController;
  let auth: AuthService;
  let h: RouterTestingHarness;
  let root: HTMLElement;
  const original = Object.getOwnPropertyDescriptor(HTMLDialogElement.prototype, 'showModal');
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
    if (!original)
      Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {
        configurable: true,
        value: function (this: HTMLDialogElement) {
          this.open = true;
        },
      });
  });
  afterEach(() => {
    if (!original) Reflect.deleteProperty(HTMLDialogElement.prototype, 'showModal');
    http.verify();
  });
  async function load(rows: FacilityReservationResponse[]) {
    http.expectOne({ method: 'GET', url: base }).flush(rows);
    http.expectOne('/api/smartPlaces/facilities').flush([
      { id: 7, status: 'ACTIVE' },
      { id: 8, status: 'CLOSED' },
    ]);
    await h.fixture.whenStable();
    h.detectChanges();
  }
  async function open(rows = [pending]) {
    h = await RouterTestingHarness.create(url);
    root = h.routeNativeElement!;
    await load(rows);
  }
  function button(text: string) {
    return Array.from(root.querySelectorAll('button')).find((b) => b.textContent.trim() === text);
  }
  async function click(text: string) {
    expect(button(text)).toBeTruthy();
    button(text)!.click();
    h.detectChanges();
    await h.fixture.whenStable();
    h.detectChanges();
  }
  function enter(selector: string, value: string) {
    const field = root.querySelector<HTMLInputElement>(selector)!;
    field.value = value;
    field.dispatchEvent(new Event(field.tagName === 'SELECT' ? 'change' : 'input'));
    h.detectChanges();
  }
  it.each(['CITIZEN', 'TECHNICIAN'] as const)('blocks %s before requesting data', async (role) => {
    auth.roles.set([role]);
    await RouterTestingHarness.create(url);
    expect(TestBed.inject(Router).url).not.toBe(url);
    http.expectNone(base);
  });
  it('checks boundaries, inactive facilities and terminal states', () => {
    const start = Date.parse(startTime),
      end = Date.parse(endTime);
    expect(eligibleActions(pending, false, start - 1)).toEqual(['reject', 'cancel']);
    expect(eligibleActions(pending, true, start)).toEqual(['reject']);
    const approved = { ...pending, status: 'APPROVED' as const };
    expect(eligibleActions(approved, true, start)).toEqual([]);
    expect(eligibleActions(approved, true, end)).toEqual(['complete']);
    for (const status of ['CANCELLED', 'REJECTED', 'COMPLETED'] as const)
      expect(eligibleActions({ ...pending, status }, true, end)).toEqual([]);
  });
  it('combines filters, exposes dates and reasons without citizen identifiers', async () => {
    auth.roles.set(['ADMIN']);
    await open([
      pending,
      {
        ...past,
        id: 22,
        facilityId: 8,
        facilityName: 'Park',
        status: 'REJECTED',
        rejectionReason: 'Unavailable',
      },
    ]);
    enter('input[type=search]', 'park');
    expect(root.querySelectorAll('tbody tr')).toHaveLength(1);
    enter('input[type=date]', '2001-05-03');
    enter('select.status', 'REJECTED');
    await click('Details · #22');
    expect(root.textContent).toContain('Unavailable');
    expect(root.textContent).not.toContain(pending.citizenId);
    const facility = root.querySelector('select')!;
    enter('select', facility.options[1].value);
    expect(root.textContent).toContain('No matching reservations');
    await click('Clear filters');
    expect(root.querySelectorAll('sp-reservation-actions')).toHaveLength(2);
    expect(root.textContent).toContain('2026');
  });
  it.each([
    ['Approve', 'APPROVED'],
    ['Reject', 'REJECTED'],
    ['Cancel', 'CANCELLED'],
    ['Complete', 'COMPLETED'],
  ] as const)(
    'sends %s and refreshes the schedule and records',
    async (label, status: ReservationStatus) => {
      const row = label === 'Complete' ? past : pending;
      await open([row]);
      await click(label);
      const reason = label === 'Reject' || label === 'Cancel';
      if (reason) {
        enter('textarea', '    ');
        await click('Confirm ' + label.toLowerCase());
        http.expectNone((r) => r.method === 'PATCH');
        enter('textarea', 'x'.repeat(1001));
        await click('Confirm ' + label.toLowerCase());
        http.expectNone((r) => r.method === 'PATCH');
        enter('textarea', '  Schedule conflict  ');
      }
      await click('Confirm ' + label.toLowerCase());
      const req = http.expectOne({ url: base + '/54/' + label.toLowerCase(), method: 'PATCH' });
      expect(req.request.body).toEqual(reason ? { reason: 'Schedule conflict' } : null);
      const updated = { ...row, status };
      req.flush(updated);
      h.detectChanges();
      TestBed.tick();
      http.expectOne('/api/smartPlaces/slots/facility/7').flush([{ id: 15, status: 'AVAILABLE' }]);
      await load([updated]);
      expect(root.querySelector('[role=status]')?.textContent).toContain('Slot #15');
      expect(root.querySelector('tbody sp-status-badge')?.textContent).toContain(
        status.toLowerCase(),
      );
    },
  );
  it('refreshes stale decisions on conflict without repeating a mutation', async () => {
    await open();
    await click('Approve');
    await click('Confirm approve');
    http.expectOne(base + '/54/approve').flush(null, { status: 409, statusText: 'Conflict' });
    h.detectChanges();
    TestBed.tick();
    await load([{ ...pending, status: 'APPROVED' }]);
    expect(root.textContent).toContain('Reservation conflict');
    expect(button('Approve')).toBeUndefined();
  });
});
