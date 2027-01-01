import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { routes } from '../../app.routes';
import { AuthService } from '../../auth';
import { charts, StatisticsOverview } from './models/statistics.model';

describe('Smart Places staff statistics', () => {
  const page = '/smart-places/manage/statistics';
  const api = '/api/smartPlaces/statistics/overview';
  const library = { id: 7, name: 'Library', reservations: 4, acceptedReservations: 2, utilizedPlaces: 5,
        offeredPlaces: 20, utilizationRate: 25, reviews: 2, averageRating: 4.5 };
  const data: StatisticsOverview = {
    asOf: '2027-01-15T10:00:00', from: null, to: null, facilityId: null,
    facilityOptions: [{ id: 7, name: 'Library' }, { id: 8, name: 'Park' }],
    totalFacilities: 2,
    facilityStatuses: { ACTIVE: 1, CLOSED: 1, UNDER_MAINTENANCE: 0, INACTIVE: 0 },
    facilityTypes: { LIBRARY: 1, SPORTS_FIELD: 0, SPORTS_CENTER: 0, CULTURAL_CENTER: 0, COMMUNITY_HALL: 0,
      PUBLIC_PARK: 1, SWIMMING_POOL: 0, YOUTH_CENTER: 0, OTHER: 0 },
    popularFacilities: [library], topRatedFacilities: [library],
    facilities: [
      library,
      { id: 8, name: 'Park', reservations: 0, acceptedReservations: 0, utilizedPlaces: 0,
        offeredPlaces: 0, utilizationRate: null, reviews: 0, averageRating: null },
    ],
    totalReservations: 4, reservationStatuses: { PENDING: 1, APPROVED: 1, CANCELLED: 1, REJECTED: 0, COMPLETED: 1 },
    reservationsByMonth: { '2026-12': 3, '2027-01': 1 }, requestedParticipants: 9, bookedParticipants: 5,
    offeredPlaces: 20, utilizedPlaces: 5, utilizationRate: 25, approvalRate: 100, cancellationRate: 25,
    totalActivities: 1, activityStatuses: { DRAFT: 0, PUBLISHED: 0, ONGOING: 0, COMPLETED: 1, CANCELLED: 0 },
    upcomingActivities: 0, totalRegistrations: 3,
    registrationStatuses: { PENDING: 0, CONFIRMED: 0, CANCELLED: 1, ATTENDED: 1, ABSENT: 1 },
    attendanceRate: 50, participationByMonth: { '2026-12': 1 },
    popularActivities: [{ id: 9, title: 'Reading', participants: 1 }],
    totalReviews: 2, averageRating: 4.5, ratings: { 1: 0, 2: 0, 3: 0, 4: 1, 5: 1 },
  };
  let http: HttpTestingController;
  let auth: AuthService;
  let h: RouterTestingHarness;
  let root: HTMLElement;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [
      provideRouter(routes, withComponentInputBinding()), provideHttpClient(), provideHttpClientTesting(),
    ] });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
    auth.username.set('staff');
    auth.roles.set(['MUNICIPAL_AGENT']);
  });
  afterEach(() => http.verify());

  async function open() {
    h = await RouterTestingHarness.create(page);
    root = h.routeNativeElement!;
    h.detectChanges();
  }
  async function settle() {
    await h.fixture.whenStable();
    h.detectChanges();
  }
  function click(text: string) {
    Array.from(root.querySelectorAll('button')).find(b => b.textContent.trim() === text)!.click();
    h.detectChanges();
    TestBed.tick();
  }
  function date(name: string, value: string) {
    const field = root.querySelector<HTMLInputElement>('input[name=' + name + ']')!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
    h.detectChanges();
  }

  it.each(['ADMIN', 'MUNICIPAL_AGENT'] as const)('renders KPIs and charts for %s', async role => {
    auth.roles.set([role]);
    await open();
    expect(root.textContent).toContain('Loading statistics');
    http.expectOne({ method: 'GET', url: api }).flush(data);
    await settle();
    const kpis = Array.from(root.querySelectorAll('sp-statistics-kpi strong'), n => n.textContent.trim());
    expect(kpis.slice(0, 6)).toEqual(['2', '4', '1', '3', '4.5 / 5', '25%']);
    expect(root.querySelectorAll('sp-statistics-chart')).toHaveLength(12);
    expect(root.textContent).toContain('2026-12');
    expect(root.textContent).toContain('Reading');
    expect(root.textContent).toContain('Unrated');
    click('Refresh');
    http.expectOne(api).flush(data);
    await settle();
  });

  it('maps accepted reservations, participation and rated hosts without counting unrated facilities', () => {
    const result = charts(data);
    expect(result.popular).toEqual([{ name: 'Library', value: 2 }]);
    expect(result.top).toEqual([{ name: 'Library', value: 4.5, note: '2 reviews' }]);
    expect(result.attendance.map(b => b.value)).toEqual([1, 1]);
    expect(result.stars.map(b => b.value)).toEqual([1, 1, 0, 0, 0]);
    expect(result.participation[0].value).toBe(1);
  });

  it('validates dates locally, applies the selected scope and resets all filters', async () => {
    await open();
    http.expectOne(api).flush(data);
    await settle();
    date('from', '2027-01-02');
    date('to', '2027-01-01');
    click('Apply filters');
    expect(root.textContent).toContain('on or before');
    http.expectNone(r => r.url === api);
    date('to', '2027-01-31');
    const select = root.querySelector('select')!;
    select.value = select.options[1].value;
    select.dispatchEvent(new Event('change'));
    h.detectChanges();
    click('Apply filters');
    const filtered = http.expectOne(req => req.url === api);
    expect(filtered.request.params.get('facilityId')).toBe('7');
    expect(filtered.request.params.get('from')).toBe('2027-01-02');
    expect(filtered.request.params.get('to')).toBe('2027-01-31');
    filtered.flush({ ...data, facilityId: 7, totalFacilities: 1, facilities: data.facilities.slice(0, 1) });
    await settle();
    click('Reset filters');
    http.expectOne(api).flush(data);
    await settle();
    expect(root.querySelector<HTMLInputElement>('input[name=from]')!.value).toBe('');
  });

  it('retries a failed request and displays an empty inventory', async () => {
    await open();
    http.expectOne(api).flush(null, { status: 503, statusText: 'Unavailable' });
    await settle();
    expect(root.textContent).toContain('Could not load statistics');
    click('Retry');
    http.expectOne(api).flush({ ...data, totalFacilities: 0, facilityOptions: [], facilities: [], popularFacilities: [], topRatedFacilities: [] });
    await settle();
    expect(root.textContent).toContain('No facilities yet');
    expect(root.querySelector('sp-statistics-chart')).toBeNull();
  });

  it('protects the staff route before issuing any statistics request', async () => {
    auth.roles.set(['CITIZEN']);
    await RouterTestingHarness.create(page);
    expect(TestBed.inject(Router).url).not.toBe(page);
    http.expectNone(r => r.url === api);
  });
});
