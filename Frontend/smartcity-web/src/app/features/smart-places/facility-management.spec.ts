import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { AuthService } from '../../auth';
import { routes } from '../../app.routes';

describe('Staff facility management', () => {
  const url = '/smart-places/manage/facilities';
  const base = '/api/smartPlaces/facilities';
  const place = {
    id: 7,
    name: 'Library',
    address: 'North',
    type: 'LIBRARY',
    capacity: 24,
    status: 'ACTIVE',
    latitude: 0,
    longitude: 32,
    managerId: 'original',
    openingHours: '9-5',
    imageUrl: null,
    description: 'Reading room',
    createdAt: '2026-01-01',
    updatedAt: null,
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
  });
  afterEach(() => http.verify());
  async function open(role: 'MUNICIPAL_AGENT' | 'ADMIN' = 'ADMIN') {
    auth.roles.set([role]);
    h = await RouterTestingHarness.create(url);
    http.expectOne(base).flush([place]);
    h.detectChanges();
    root = h.routeNativeElement!;
    // jsdom provides the dialog element but does not implement the browser modal API.
    if (!HTMLDialogElement.prototype.showModal) {
      Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {
        configurable: true,
        value: function (this: HTMLDialogElement) {
          this.open = true;
        },
      });
    }
  }
  async function click(text: string) {
    const button = Array.from(root.querySelectorAll('button')).find(
      (b) => b.textContent.trim() === text,
    );
    expect(button).toBeTruthy();
    button!.click();
    h.detectChanges();
    await h.fixture.whenStable();
    h.detectChanges();
  }
  function enter(name: string, value: string) {
    const input = root.querySelector<HTMLInputElement>('input[name="' + name + '"]')!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
    h.detectChanges();
  }
  it('redirects citizens before loading management', async () => {
    auth.roles.set(['CITIZEN']);
    await RouterTestingHarness.create(url);
    expect(TestBed.inject(Router).url).toBe('/citizen');
  });
  it('validates creation and adds the server response to the table', async () => {
    await open();
    await click('+ Add facility');
    enter('name', 'New centre');
    enter('address', 'West');
    enter('capacity', '1.5');
    await click('Save facility');
    http.expectNone(base);
    enter('capacity', '40');
    await click('Save facility');
    const req = http.expectOne({ method: 'POST', url: base });
    expect(req.request.body.capacity).toBe(40);
    req.flush({ ...place, id: 8, name: 'New centre' }, { status: 201, statusText: 'Created' });
    h.detectChanges();
    expect(root.querySelectorAll('tbody tr')).toHaveLength(2);
  });
  it('preserves the manager and optional fields on PUT and handles errors', async () => {
    await open('MUNICIPAL_AGENT');
    await click('Edit');
    enter('name', 'Renamed');
    await click('Save changes');
    const req = http.expectOne({ method: 'PUT', url: base + '/7' });
    const { id, status, createdAt, updatedAt, ...body } = place;
    expect(req.request.body).toEqual({ ...body, name: 'Renamed' });
    req.flush(null, { status: 409, statusText: 'Conflict' });
    h.detectChanges();
    expect(root.querySelector('[role=alert]')?.textContent).toContain('conflicts');
    await click('Save changes');
    http.expectOne(base + '/7').flush({ ...place, name: 'Renamed' });
    h.detectChanges();
    expect(root.querySelector('tbody')?.textContent).toContain('Renamed');
  });
  it('patches a selected status as a query parameter', async () => {
    await open();
    await click('Change status');
    const select = root.querySelector('dialog select') as HTMLSelectElement;
    select.value = 'UNDER_MAINTENANCE';
    select.dispatchEvent(new Event('change'));
    h.detectChanges();
    await click('Save status');
    const req = http.expectOne({
      method: 'PATCH',
      url: base + '/7/status?status=UNDER_MAINTENANCE',
    });
    expect(req.request.body).toBeNull();
    req.flush({ ...place, status: 'UNDER_MAINTENANCE' });
    h.detectChanges();
    expect(root.querySelector('tbody')?.textContent).toContain('under maintenance');
  });
  it('requires confirmation and retains the inactive row on 204', async () => {
    await open();
    await click('Deactivate');
    await click('Cancel');
    http.expectNone(base + '/7');
    await click('Deactivate');
    await click('Confirm deactivation');
    http
      .expectOne({ method: 'DELETE', url: base + '/7' })
      .flush(null, { status: 204, statusText: 'No Content' });
    h.detectChanges();
    expect(root.querySelector('tbody')?.textContent).toContain('inactive');
    expect(root.querySelector('tbody')?.textContent).not.toContain('Deactivate');
  });
});
