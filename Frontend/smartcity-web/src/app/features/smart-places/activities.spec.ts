import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../auth';
import { routes } from '../../app.routes';
import {
  allowedTargets,
  validateActivity,
  CommunityActivityResponse,
} from './models/activity.model';
import { ActivityRegistrationResponse, canWithdraw } from './models/registration.model';
import { PublicFacilityResponse } from './models/facility.model';
describe('Community activities', () => {
  const url = '/smart-places/activities',
    staff = '/smart-places/manage/activities';
  const base = '/api/smartPlaces/activities',
    facilities = '/api/smartPlaces/facilities';
  const startTime = '2099-05-03T10:00:00',
    endTime = '2099-05-03T11:30:00';
  const host: PublicFacilityResponse = {
    id: 7,
    name: 'Library',
    type: 'LIBRARY',
    status: 'ACTIVE',
    capacity: 20,
    address: 'West',
    managerId: null,
    imageUrl: null,
    description: null,
    openingHours: null,
    latitude: null,
    longitude: null,
    createdAt: startTime,
    updatedAt: startTime,
  };
  const activity: CommunityActivityResponse = {
    id: 54,
    facilityId: 7,
    facilityName: 'Library',
    title: 'Reading',
    status: 'PUBLISHED',
    startTime,
    endTime,
    registeredParticipants: 4,
    remainingPlaces: 6,
    capacity: 10,
    organizerId: 'staff-id',
    description: 'Join the discussion',
    imageUrl: null,
    createdAt: startTime,
    updatedAt: startTime,
  };
  const draft: CommunityActivityResponse = {
    ...activity,
    status: 'DRAFT',
    title: 'Private draft',
    id: 55,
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
    auth.roles.set(['CITIZEN']);
    Object.defineProperty(auth, 'subject', { value: 'staff-id' });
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
  async function open(path: string) {
    h = await RouterTestingHarness.create(path);
    root = h.routeNativeElement!;
  }
  async function load(rows: CommunityActivityResponse[]) {
    http.expectOne(base).flush(rows);
    http
      .expectOne(facilities)
      .flush([host, { ...host, id: 8, status: 'CLOSED', name: 'Closed hall' }]);
    await settle();
  }
  function button(text: string) {
    return Array.from(root.querySelectorAll('button')).find((b) => b.textContent.trim() === text);
  }
  async function click(text: string) {
    expect(button(text)).toBeTruthy();
    button(text)!.click();
    await settle();
  }
  function enter(selector: string, value: string) {
    const field = root.querySelector<HTMLInputElement>(selector)!;
    field.value = value;
    field.dispatchEvent(new Event(field.tagName === 'SELECT' ? 'change' : 'input'));
    h.detectChanges();
  }
  it('shows only upcoming publications, with occupancy, duration and combined filters', async () => {
    await open(url);
    http
      .expectOne(base + '/upcoming')
      .flush([
        draft,
        activity,
        { ...activity, id: 2, startTime: '2001-02-01T10:00:00' },
        { ...activity, id: 3, title: 'Workshop', facilityId: 8, facilityName: 'Park' },
      ]);
    await settle();
    expect(root.querySelectorAll('sp-activity-card')).toHaveLength(2);
    const progress = root.querySelector('progress')!;
    expect(progress.value).toBe(4);
    expect(progress.max).toBe(10);
    expect(root.textContent).toContain('6 places left');
    expect(root.textContent).toContain('1 hr 30 min');
    enter('input[type=search]', 'read');
    enter('input[type=date]', '2099-05-03');
    expect(root.querySelectorAll('sp-activity-card')).toHaveLength(1);
    enter('select', root.querySelector('select')!.options[2].value);
    expect(root.textContent).toContain('No matching activities');
    await click('Clear filters');
    expect(root.querySelectorAll('sp-activity-card')).toHaveLength(2);
    expect(root.textContent).not.toContain('Manage activities');
  });
  it('hides drafts and inactive hosts on direct links', async () => {
    await open(url + '/55');
    http.expectOne(base + '/55').flush(draft);
    await settle();
    expect(root.textContent).not.toContain(draft.title);
    await h.navigateByUrl(url + '/54');
    http.expectOne(base + '/54').flush(activity);
    http.expectOne(facilities + '/7').flush({ ...host, status: 'CLOSED' });
    await settle();
    expect(root.textContent).not.toContain(activity.title);
  });
  const registrations = '/api/smartPlaces/registrations';
  const mine = registrations + '/citizen/staff-id';
  const remaining = registrations + '/activity/54/remaining';
  const history = '/smart-places/my-registrations';
  const confirmed: ActivityRegistrationResponse = {
    id: 81, activityId: 54, activityTitle: activity.title, facilityId: 7,
    facilityName: host.name, citizenId: 'staff-id', registrationDate: '2026-01-01T12:00:00',
    activityStartTime: startTime, activityEndTime: endTime, status: 'CONFIRMED', cancelledAt: null,
  };
  const cancelled: ActivityRegistrationResponse = { ...confirmed, status: 'CANCELLED' };

  async function loadDetail(rows: ActivityRegistrationResponse[], places: number) {
    h.detectChanges();
    await Promise.resolve();
    http.expectOne(base + '/54').flush(activity);
    http.expectOne(facilities + '/7').flush(host);
    http.expectOne(mine).flush(rows);
    http.expectOne(remaining).flush(places);
    await settle();
  }

  function press(text: string) {
    const target = button(text);
    expect(target).toBeTruthy();
    target!.click();
    h.detectChanges();
  }

  it('shows published details and registers once using the authenticated identity', async () => {
    await open(url + '/54');
    await loadDetail([], 6);
    expect(root.textContent).toContain(activity.description!);
    expect(root.textContent).toContain('6 places left');
    press('Register');
    const saving = button('Registering...')!;
    expect(saving.disabled).toBe(true);
    saving.click();
    const request = http.expectOne({ method: 'POST', url: registrations });
    expect(request.request.body).toEqual({ activityId: 54 });
    request.flush(confirmed, { status: 201, statusText: 'Created' });
    await loadDetail([confirmed], 5);
    expect(root.textContent).toContain('Registration confirmed');
    expect(root.textContent).toContain('5 places left');
    expect(root.textContent).toContain('already registered');
    expect(button('Register')).toBeUndefined();
    expect(button('Cancel registration')).toBeTruthy();
  });

  it('keeps the description but blocks writes when personal registration lookup fails', async () => {
    await open(url + '/54');
    http.expectOne(base + '/54').flush(activity);
    http.expectOne(facilities + '/7').flush(host);
    http.expectOne(remaining).flush(6);
    http.expectOne(mine).flush(null, { status: 503, statusText: 'Unavailable' });
    await settle();
    expect(root.textContent).toContain(activity.description!);
    expect(button('Register')).toBeUndefined();
    press('Retry');
    await loadDetail([confirmed], 5);
    expect(button('Cancel registration')).toBeTruthy();
  });

  it('keeps staff-only activity details read-only without fetching personal history', async () => {
    auth.roles.set(['MUNICIPAL_AGENT']);
    await open(url + '/54');
    http.expectOne(base + '/54').flush(activity);
    http.expectOne(facilities + '/7').flush(host);
    await settle();
    expect(root.textContent).toContain(activity.description!);
    expect(root.querySelector('button')).toBeNull();
    http.expectNone(mine);
  });

  it('disables registration for a full activity even when the earlier detail had room', async () => {
    await open(url + '/54');
    await loadDetail([], 0);
    expect(button('Register')!.disabled).toBe(true);
    expect(root.textContent).toContain('Full');
    http.expectNone(registrations);
  });

  it.each(['DRAFT', 'CANCELLED', 'ONGOING', 'COMPLETED', 'PAST'])(
    'does not offer registration for %s activities', async state => {
      await open(url + '/54');
      http.expectOne(base + '/54').flush(state === 'PAST'
        ? { ...activity, startTime: '2001-01-01T00:00:00', endTime: '2001-01-01T02:00:00' }
        : { ...activity, status: state });
      await settle();
      expect(button('Register')).toBeUndefined();
      http.expectNone(mine);
    },
  );

  it('allows cancellation even when full and permits re-registration after refreshing', async () => {
    await open(url + '/54');
    await loadDetail([confirmed], 0);
    press('Cancel registration');
    http.expectNone(registrations + '/81/cancel');
    press('Confirm cancellation');
    const request = http.expectOne({ method: 'PATCH', url: registrations + '/81/cancel' });
    expect(request.request.body).toBeNull();
    request.flush(cancelled);
    await loadDetail([cancelled], 1);
    expect(root.textContent).toContain('Registration cancelled');
    expect(root.querySelector('progress')!.value).toBe(9);
    press('Register again');
    http.expectOne({ method: 'POST', url: registrations }).flush(confirmed);
    await loadDetail([confirmed], 0);
    expect(button('Register again')).toBeUndefined();
  });

  it('refreshes after a registration conflict without replaying the POST', async () => {
    await open(url + '/54');
    await loadDetail([], 1);
    press('Register');
    http.expectOne(registrations).flush(null, { status: 409, statusText: 'Conflict' });
    await loadDetail([], 0);
    expect(root.textContent).toContain('Registration conflict');
    expect(button('Register')!.disabled).toBe(true);
    http.expectNone(registrations);
  });

  it('restricts withdrawal at the exact start and for terminal records', () => {
    const start = Date.parse(startTime);
    expect(canWithdraw(confirmed, start - 1)).toBe(true);
    expect(canWithdraw({ ...confirmed, status: 'PENDING' }, start - 1)).toBe(true);
    expect(canWithdraw(confirmed, start)).toBe(false);
    expect(canWithdraw(cancelled, start - 1)).toBe(false);
    expect(canWithdraw({ ...confirmed, status: 'ABSENT' }, start - 1)).toBe(false);
  });

  it('shows only personal history, including attendance, search, status and date ordering', async () => {
    await open(history);
    http.expectOne(mine).flush([
      confirmed,
      { ...confirmed, id: 82, activityTitle: 'Foreign', citizenId: 'other' },
      { ...confirmed, id: 83, activityTitle: 'Painting', status: 'ATTENDED',
        activityStartTime: '2025-01-10T09:00:00', activityEndTime: '2025-01-10T11:00:00' },
    ]);
    await settle();
    expect(root.querySelectorAll('article')).toHaveLength(2);
    expect(root.textContent).not.toContain('Foreign');
    expect(root.querySelectorAll('article a[href="/smart-places/activities/54"]')).toHaveLength(1);
    expect(root.querySelector('article')!.textContent).toContain('Reading');
    expect(root.querySelectorAll('article button')).toHaveLength(1);
    await click('Activity date: latest first');
    expect(root.querySelector('article')!.textContent).toContain('Painting');
    expect(root.textContent).toContain('attended');
    enter('input[type=search]', 'paint');
    expect(root.querySelectorAll('article')).toHaveLength(1);
    enter('select', 'CONFIRMED');
    expect(root.textContent).toContain('No matching registrations');
  });

  it.each([200, 409])('refreshes personal history and remaining places after cancellation %i', async status => {
    await open(history);
    http.expectOne(mine).flush([confirmed]);
    await settle();
    press('Cancel registration');
    press('Confirm cancellation');
    const patch = http.expectOne({ method: 'PATCH', url: registrations + '/81/cancel' });
    if (status === 409) patch.flush(null, { status, statusText: 'Conflict' });
    else patch.flush(cancelled);
    h.detectChanges();
    await Promise.resolve();
    http.expectOne(mine).flush([cancelled]);
    http.expectOne(remaining).flush(7);
    await settle();
    expect(root.textContent).toContain(status === 409 ? 'Registration conflict' : 'Registration cancelled');
    expect(root.textContent).toContain('7 places currently available');
    expect(button('Cancel registration')).toBeUndefined();
  });

  it('shows loading, error, retry and empty history', async () => {
    await open(history);
    h.detectChanges();
    expect(root.textContent).toContain('Loading your registrations');
    http.expectOne(mine).flush(null, { status: 500, statusText: 'Failed' });
    await settle();
    expect(root.textContent).toContain('Could not load');
    press('Retry');
    await Promise.resolve();
    http.expectOne(mine).flush([]);
    await settle();
    expect(root.textContent).toContain('no activity registrations yet');
  });

  it('prevents staff-only accounts from loading the citizen history route', async () => {
    auth.roles.set(['MUNICIPAL_AGENT']);
    await open(history);
    expect(TestBed.inject(Router).url).not.toBe(history);
    http.expectNone(mine);
  });
  it('redirects citizens before loading staff data', async () => {
    await open(staff);
    expect(TestBed.inject(Router).url).toBe('/citizen');
  });
  it('enforces lifecycle boundaries including direct completion and terminal states', () => {
    const start = Date.parse(startTime),
      end = Date.parse(endTime);
    expect(allowedTargets(draft, host, start - 1)).toEqual(['PUBLISHED', 'CANCELLED']);
    expect(allowedTargets(draft, { ...host, status: 'CLOSED' }, start - 1)).toEqual(['CANCELLED']);
    expect(allowedTargets(draft, { ...host, capacity: 9 }, start - 1)).toEqual(['CANCELLED']);
    expect(allowedTargets(draft, host, start)).toEqual(['CANCELLED']);
    expect(allowedTargets(activity, host, start)).toEqual(['ONGOING', 'CANCELLED']);
    expect(allowedTargets(activity, host, end)).toEqual(['COMPLETED', 'CANCELLED']);
    expect(allowedTargets({ ...activity, status: 'ONGOING' }, host, end - 1)).toEqual([
      'CANCELLED',
    ]);
    for (const status of ['COMPLETED', 'CANCELLED'] as const)
      expect(allowedTargets({ ...activity, status }, host, end)).toEqual([]);
  });
  it('validates future dates, capacity and interval overlaps', () => {
    expect(validateActivity({ ...draft, capacity: 21 }, host, [], [])).toContain('Capacity');
    expect(validateActivity({ ...draft, startTime: '2001-03-01T12:00' }, host, [], [])).toContain(
      'future',
    );
    expect(validateActivity({ ...draft, endTime: startTime }, host, [], [])).toContain('after');
    expect(validateActivity(draft, host, [activity], [])).toContain('overlaps');
    expect(validateActivity(draft, host, [{ ...activity, status: 'CANCELLED' }], [])).toBe('');
    const slot = {
      id: 2,
      facilityId: 7,
      facilityName: 'Library',
      startTime,
      endTime,
      status: 'BLOCKED' as const,
      maxReservations: 3,
    };
    expect(validateActivity(draft, host, [], [slot])).toContain('slot');
    expect(
      validateActivity(
        draft,
        host,
        [],
        [{ ...slot, startTime: endTime, endTime: '2099-05-03T12:30' }],
      ),
    ).toBe('');
  });
  it('creates a draft with the signed-in organizer and only request fields', async () => {
    auth.roles.set(['MUNICIPAL_AGENT']);
    await open(staff);
    await load([]);
    await click('+ New activity');
    const select = root.querySelector<HTMLSelectElement>('select[name=facilityId]')!;
    expect(select.options).toHaveLength(2);
    enter('select[name=facilityId]', select.options[1].value);
    TestBed.tick();
    http.expectOne('/api/smartPlaces/slots/facility/7').flush([]);
    await settle();
    enter('[name=title]', draft.title);
    enter('[name=startTime]', startTime.slice(0, 16));
    enter('[name=endTime]', endTime.slice(0, 16));
    enter('[name=capacity]', '10');
    await click('Save draft');
    const req = http.expectOne({ method: 'POST', url: base });
    expect(req.request.body).toEqual({
      title: draft.title,
      facilityId: 7,
      organizerId: 'staff-id',
      description: null,
      imageUrl: null,
      capacity: 10,
      startTime: startTime.slice(0, 16),
      endTime: endTime.slice(0, 16),
    });
    req.flush(draft);
    await settle();
    expect(button('Publish')).toBeTruthy();
  });
  async function editActivity(row: CommunityActivityResponse) {
    auth.roles.set(['MUNICIPAL_AGENT']);
    await open(staff);
    await load([row]);
    press('Edit');
    TestBed.tick();
    http.expectOne('/api/smartPlaces/slots/facility/7').flush([]);
    await settle();
  }

  it('offers edit only for draft and published rows and retains participant links', async () => {
    auth.roles.set(['ADMIN']);
    await open(staff);
    await load([draft, activity, { ...activity, id: 56, status: 'ONGOING' },
      { ...activity, id: 57, status: 'COMPLETED' }, { ...activity, id: 58, status: 'CANCELLED' }]);
    const rows = Array.from(root.querySelectorAll('tbody tr'));
    expect(rows.filter(r => r.textContent.includes('Edit'))).toHaveLength(2);
    expect(root.querySelectorAll('tbody a')).toHaveLength(5);
  });

  it('prefills the draft, validates corrections, confirms once and reloads the saved activity', async () => {
    const existing = { ...draft, organizerId: 'original', registeredParticipants: 0 };
    await editActivity(existing);
    const field = (name: string) => root.querySelector<HTMLInputElement>('[name=' + name + ']')!;
    expect(field('title').value).toBe(draft.title);
    expect(field('description').value).toBe(draft.description);
    expect(field('organizerId').value).toBe('original');
    expect(field('startTime').value).toContain(startTime.slice(0, 16));
    expect(field('capacity').value).toBe('10');
    expect(field('facilityId').disabled).toBe(false);
    enter('[name=title]', '   ');
    press('Save changes');
    expect(root.textContent).toContain('Enter a title');
    enter('[name=title]', 'New reading');
    enter('[name=endTime]', startTime.slice(0, 16));
    press('Save changes');
    expect(root.textContent).toContain('End time must be after');
    enter('[name=endTime]', endTime.slice(0, 16));
    enter('[name=capacity]', '21');
    press('Save changes');
    expect(root.textContent).toContain('Capacity must be');
    enter('[name=capacity]', '12');
    enter('[name=organizerId]', 'new-organizer');
    press('Save changes');
    press('Go back');
    http.expectNone(req => req.method === 'PUT');
    press('Save changes');
    press('Confirm changes');
    const req = http.expectOne({ method: 'PUT', url: base + '/55' });
    expect(req.request.body).toEqual({
      title: 'New reading', description: draft.description, imageUrl: null,
      capacity: 12, facilityId: 7, organizerId: 'new-organizer', startTime,
      endTime: endTime.slice(0, 16),
    });
    expect(root.querySelector<HTMLButtonElement>('dialog button')!.disabled).toBe(true);
    const updated = { ...existing, ...req.request.body };
    req.flush(updated);
    h.detectChanges();
    TestBed.tick();
    await load([updated]);
    expect(root.querySelector('sp-activity-form')).toBeNull();
    expect(root.querySelector('tbody')!.textContent).toContain('New reading');
    expect(root.textContent).toContain('Changes saved');
  });

  it('locks published schedules with registrations and refreshes conflicts without retrying PUT', async () => {
    await editActivity(activity);
    for (const name of ['facilityId', 'startTime', 'endTime']) {
      expect(root.querySelector<HTMLInputElement>('[name=' + name + ']')!.disabled).toBe(true);
    }
    enter('[name=capacity]', '3');
    press('Save changes');
    expect(root.textContent).toContain('active registration count');
    enter('[name=capacity]', '4');
    press('Save changes');
    press('Confirm changes');
    const req = http.expectOne({ method: 'PUT', url: base + '/54' });
    expect(req.request.body.startTime).toBe(startTime);
    expect(req.request.body.endTime).toBe(endTime);
    expect(req.request.body.facilityId).toBe(7);
    req.flush({ detail: 'Capacity cannot be lower than the active registration count.' },
      { status: 409, statusText: 'Conflict' });
    h.detectChanges();
    TestBed.tick();
    await load([{ ...activity, registeredParticipants: 5 }]);
    expect(root.textContent).toContain('Changes were not saved');
    expect(root.querySelector('progress')!.value).toBe(5);
    http.expectNone(request => request.method === 'PUT');
  });

  it('confirms transitions, updates badges and reloads stale records after a conflict', async () => {
    auth.roles.set(['ADMIN']);
    await open(staff);
    await load([draft]);
    await click('Publish');
    await click('Go back');
    http.expectNone((r) => r.method === 'PATCH');
    await click('Publish');
    await click('Confirm publish');
    const req = http.expectOne({ method: 'PATCH', url: base + '/55/status?status=PUBLISHED' });
    expect(req.request.body).toBeNull();
    req.flush({ ...draft, status: 'PUBLISHED' });
    await settle();
    expect(button('Publish')).toBeUndefined();
    await click('Cancel');
    expect(root.textContent).toContain('pending and confirmed registrations');
    await click('Confirm cancel');
    http
      .expectOne(base + '/55/status?status=CANCELLED')
      .flush(null, { status: 409, statusText: 'Conflict' });
    h.detectChanges();
    TestBed.tick();
    await load([{ ...draft, status: 'CANCELLED' }]);
    expect(root.textContent).toContain('Activity conflict');
    expect(button('Cancel')).toBeUndefined();
  });
});
