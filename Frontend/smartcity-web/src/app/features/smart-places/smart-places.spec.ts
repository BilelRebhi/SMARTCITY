import { TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../auth';
import { routes } from '../../app.routes';

describe('Smart Places exploration', () => {
  let http: HttpTestingController;
  let auth: AuthService;
  const base = '/api/smartPlaces/facilities';
  const active = {
    id: 1,
    status: 'ACTIVE',
    name: 'Library',
    type: 'LIBRARY',
    address: 'Main',
    capacity: 30,
    openingHours: '9–5',
    imageUrl: '/image.jpg',
  };
  const closed = { ...active, id: 2, name: 'Park', status: 'CLOSED', type: 'PUBLIC_PARK' };
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    auth = TestBed.inject(AuthService);
    auth.username.set('user');
    auth.roles.set(['CITIZEN']);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  async function catalogue() {
    const h = await RouterTestingHarness.create('/smart-places');
    http.expectOne(base + (auth.staff() ? '' : '/status/ACTIVE')).flush([active, closed]);
    http.expectOne('/api/smartPlaces/activities/upcoming').flush([]);
    h.detectChanges();
    for (const facilityId of auth.staff() ? [1, 2] : [1]) {
      http
        .expectOne('/api/smartPlaces/reviews/facility/' + facilityId + '/average')
        .flush({ facilityId, averageRating: null, totalReviews: 0 });
    }
    await h.fixture.whenStable();
    h.detectChanges();
    return h;
  }
  it('keeps inactive cards out of citizen results and replaces failed images', async () => {
    const h = await catalogue();
    const root = h.routeNativeElement!;
    expect(root.querySelectorAll('article')).toHaveLength(1);
    expect(root.querySelector('article')?.textContent).toContain('Library');
    const img = root.querySelector('img')!;
    expect(img.getAttribute('src')).toContain('/image.jpg');
    img.dispatchEvent(new Event('error'));
    h.detectChanges();
    expect(root.querySelector('sp-facility-image svg')).toBeTruthy();
  });
  it('combines staff filters and clears them', async () => {
    auth.roles.set(['ADMIN']);
    const h = await catalogue();
    const root = h.routeNativeElement!;
    const search = root.querySelector('input')!;
    const [type, status] = Array.from(root.querySelectorAll('select'));
    function change(field: HTMLInputElement | HTMLSelectElement, value: string) {
      field.value = value;
      field.dispatchEvent(new Event(field === search ? 'input' : 'change'));
      h.detectChanges();
    }
    change(status, 'CLOSED');
    expect(root.querySelector('article')?.textContent).toContain('Park');
    change(type, 'LIBRARY');
    expect(root.querySelector('article')).toBeNull();
    change(status, '');
    change(search, ' PARK ');
    expect(root.querySelector('article')).toBeNull();
    change(search, ' liB ');
    expect(root.querySelector('article')?.textContent).toContain('Library');
    root.querySelector<HTMLButtonElement>('sp-search-filters button')!.click();
    h.detectChanges();
    expect(root.querySelectorAll('article')).toHaveLength(2);
  });
  it('hides inactive details and retrieves times on an active direct link', async () => {
    const h = await RouterTestingHarness.create('/smart-places/facilities/2');
    http.expectOne(base + '/2').flush(closed);
    await h.fixture.whenStable();
    h.detectChanges();
    expect(h.routeNativeElement?.textContent).toContain('unavailable');
    await h.navigateByUrl('/smart-places/facilities/1');
    http.expectOne(base + '/1').flush(active);
    await Promise.resolve();
    h.detectChanges();
    http.expectOne('/api/smartPlaces/reviews/facility/1').flush([]);
    http.expectOne('/api/smartPlaces/reviews/facility/1?eligibility=true')
      .flush({ eligible: false, alreadyReviewed: false, reviewId: null, reason: 'No usage yet.' });
    await h.fixture.whenStable();
    h.detectChanges();
    expect(h.routeNativeElement?.textContent).toContain('Library');
    http.expectOne('/api/smartPlaces/slots/facility/1/available').flush([]);
  });
});
