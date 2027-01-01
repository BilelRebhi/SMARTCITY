import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../auth';
import { routes } from '../../app.routes';
import { CommunityActivityResponse } from './models/activity.model';
import { registrationActions, ActivityRegistrationResponse } from './models/registration.model';

describe('Activity participants', () => {
  const path = '/smart-places/manage/activities/54/participants';
  const activities = '/api/smartPlaces/activities',
    base = '/api/smartPlaces/registrations';
  const startTime = '2099-05-03T10:00:00',
    endTime = '2099-05-03T11:30:00';
  const future: CommunityActivityResponse = {
    id: 54,
    facilityId: 7,
    facilityName: 'Library',
    title: 'Reading',
    status: 'PUBLISHED',
    startTime,
    endTime,
    registeredParticipants: 1,
    remainingPlaces: 9,
    capacity: 10,
    organizerId: 'staff-id',
    description: null,
    imageUrl: null,
    createdAt: startTime,
    updatedAt: startTime,
  };
  const ongoing: CommunityActivityResponse = {
    ...future,
    status: 'ONGOING',
    startTime: '2001-01-01T09:00:00',
    remainingPlaces: 0,
  };
  const completed: CommunityActivityResponse = {
    ...ongoing,
    status: 'COMPLETED',
    endTime: '2001-01-01T10:00:00',
  };
  const row: ActivityRegistrationResponse = {
    id: 42,
    citizenId: 'hidden-keycloak-subject',
    activityId: 54,
    activityTitle: 'Reading',
    facilityId: 7,
    facilityName: 'Library',
    activityStartTime: startTime,
    activityEndTime: endTime,
    registrationDate: '2026-03-01T09:00:00',
    status: 'CONFIRMED',
    cancelledAt: null,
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
    auth.username.set('user');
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
  async function settle() {
    h.detectChanges();
    await h.fixture.whenStable();
    h.detectChanges();
  }
  async function refresh(
    activity: CommunityActivityResponse,
    rows: ActivityRegistrationResponse[],
  ) {
    h.detectChanges();
    TestBed.tick();
    http.expectOne({ method: 'GET', url: activities + '/54' }).flush(activity);
    http.expectOne({ method: 'GET', url: base + '/activity/54' }).flush(rows);
    await settle();
  }
  async function open(activity = future, rows = [row]) {
    h = await RouterTestingHarness.create(path);
    root = h.routeNativeElement!;
    await refresh(activity, rows);
  }
  function button(text: string) {
    return Array.from(root.querySelectorAll('button')).find((b) => b.textContent.trim() === text);
  }
  async function click(text: string) {
    expect(button(text)).toBeTruthy();
    button(text)!.click();
    await settle();
  }
  it.each(['CITIZEN', 'TECHNICIAN'] as const)(
    'keeps %s out before fetching records',
    async (role) => {
      auth.roles.set([role]);
      await RouterTestingHarness.create(path);
      expect(TestBed.inject(Router).url).not.toBe(path);
      http.expectNone((r) => r.url.startsWith(base));
    },
  );
  it('links to participants for every activity, including completed activities', async () => {
    auth.roles.set(['ADMIN']);
    h = await RouterTestingHarness.create('/smart-places/manage/activities');
    root = h.routeNativeElement!;
    http.expectOne(activities).flush([completed, { ...future, id: 83 }]);
    http.expectOne('/api/smartPlaces/facilities').flush([]);
    await settle();
    expect(Array.from(root.querySelectorAll('tbody a'), (a) => a.getAttribute('href'))).toEqual([
      path,
      path.replace('54', '83'),
    ]);
  });
  it('keeps totals independent of filters and omits identity fields', async () => {
    await open(future, [row, { ...row, id: 73, status: 'CANCELLED' }]);
    expect(root.innerHTML).not.toContain(row.citizenId);
    expect(root.textContent).toContain('2026');
    const totals = root.querySelector('sp-registration-statistics')!;
    expect(totals.querySelector('dd')!.textContent).toBe('2');
    expect(totals.textContent).toContain('9 remaining places');
    const input = root.querySelector('input')!;
    input.value = '#42';
    input.dispatchEvent(new Event('input'));
    h.detectChanges();
    expect(root.querySelectorAll('tbody tr')).toHaveLength(1);
    const select = root.querySelector('select')!;
    select.value = 'CANCELLED';
    select.dispatchEvent(new Event('change'));
    h.detectChanges();
    expect(root.textContent).toContain('No matching registrations');
    expect(totals.querySelector('dd')!.textContent).toBe('2');
    await click('Clear filters');
    expect(root.querySelectorAll('tbody tr')).toHaveLength(2);
  });
  it('enforces eligibility at the start boundary and for terminal registrations', () => {
    const start = Date.parse(startTime);
    expect(registrationActions({ ...row, status: 'PENDING' }, future, start - 1)).toEqual([
      'cancel',
    ]);
    expect(registrationActions(row, future, start)).toEqual([]);
    expect(registrationActions(row, ongoing, start)).toEqual(['attended']);
    expect(registrationActions(row, completed, start)).toEqual(['attended', 'absent']);
    for (const status of ['PENDING', 'ATTENDED', 'ABSENT', 'CANCELLED'] as const)
      expect(registrationActions({ ...row, status }, completed, start)).toEqual([]);
  });
  it('cancels only after confirmation and reloads participant counts and capacity', async () => {
    await open();
    await click('Cancel registration');
    await click('Go back');
    http.expectNone((r) => r.method === 'PATCH');
    await click('Cancel registration');
    await click('Confirm cancellation');
    const req = http.expectOne({ url: base + '/42/cancel', method: 'PATCH' });
    expect(req.request.body).toBeNull();
    const cancelled = { ...row, status: 'CANCELLED' as const };
    req.flush(cancelled);
    await refresh({ ...future, registeredParticipants: 0, remainingPlaces: 10 }, [cancelled]);
    expect(root.textContent).toContain('10 remaining places');
    expect(button('Cancel registration')).toBeUndefined();
  });
  it.each(['attended', 'absent'] as const)('marks a confirmed participant %s', async (action) => {
    const activity = action === 'absent' ? completed : ongoing;
    await open(activity);
    if (action === 'attended') expect(button('Mark absent')).toBeUndefined();
    await click('Mark ' + action);
    await click('Confirm ' + action);
    const req = http.expectOne({
      method: 'PATCH',
      url: base + '/42/attendance?attended=' + (action === 'attended'),
    });
    expect(req.request.body).toBeNull();
    const updated: ActivityRegistrationResponse = {
      ...row,
      status: action === 'attended' ? 'ATTENDED' : 'ABSENT',
    };
    req.flush(updated);
    await refresh(activity, [updated]);
    expect(root.querySelector('tbody sp-status-badge')?.textContent).toContain(action);
    expect(root.querySelector('tbody button')).toBeNull();
  });
  it('reloads stale registration and activity information after a conflict', async () => {
    await open(ongoing);
    await click('Mark attended');
    await click('Confirm attended');
    http
      .expectOne(base + '/42/attendance?attended=true')
      .flush(null, { status: 409, statusText: 'Conflict' });
    await refresh(completed, [{ ...row, status: 'ABSENT' }]);
    expect(root.textContent).toContain('Registration conflict');
    expect(button('Mark attended')).toBeUndefined();
  });
  it('handles activities with no registrations', async () => {
    await open({ ...future, remainingPlaces: 10, registeredParticipants: 0 }, []);
    expect(root.textContent).toContain('No registrations');
    expect(root.querySelector('progress')!.value).toBe(0);
  });
});
