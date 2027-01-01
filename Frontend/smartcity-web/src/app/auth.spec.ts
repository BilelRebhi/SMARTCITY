import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors, HttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { apiToken, AuthService, allowRoles, Role } from './auth';
import { firstValueFrom } from 'rxjs';
import { vi } from 'vitest';

describe('Realm access', () => {
  it.each([
    ['CITIZEN', '/citizen'], ['ADMIN', '/admin'], ['TECHNICIAN', '/technician'],
    ['MUNICIPAL_AGENT', '/agent'], ['unrelated', '/pending']
  ])('loads %s on sign-in before the first token refresh', async (role, path) => {
    const auth = new AuthService();
    const client = auth['client'];
    vi.spyOn(client, 'init').mockResolvedValue(true);
    vi.spyOn(client, 'hasRealmRole').mockImplementation(name => name === role);
    await auth.init();
    sessionStorage.removeItem('smartcity.signedIn');
    expect(auth.username()).toBeTruthy();
    expect(auth.dashboard()).toBe(path);
  });

  it('selects the dashboard and restricts management', () => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    const auth = TestBed.inject(AuthService);
    expect(auth.dashboard()).toBe('/pending');
    const cases: [Role, string, boolean][] = [
      ['CITIZEN', '/citizen', false], ['TECHNICIAN', '/technician', false],
      ['MUNICIPAL_AGENT', '/agent', true], ['ADMIN', '/admin', true]
    ];
    for (const [role, path, allowed] of cases) {
      auth.roles.set([role]);
      expect(auth.dashboard()).toBe(path);
      const check = allowRoles('ADMIN', 'MUNICIPAL_AGENT');
      const result = TestBed.runInInjectionContext(() =>
        check(TestBed.inject(Router).routerState.snapshot.root, TestBed.inject(Router).routerState.snapshot));
      expect(result === true).toBe(allowed);
    }
  });
});

describe('API authentication', () => {
  const accessToken = vi.fn(async () => 'fresh-token');
  beforeEach(() => {
    accessToken.mockClear();
    TestBed.configureTestingModule({ providers: [
      provideHttpClient(withInterceptors([apiToken])),
      provideHttpClientTesting(),
      { provide: AuthService, useValue: { accessToken } }
    ] });
  });

  it('adds the current bearer token to local API calls', async () => {
    const result = firstValueFrom(TestBed.inject(HttpClient).get('/api/events'));
    await Promise.resolve();
    const req = TestBed.inject(HttpTestingController).expectOne('/api/events');
    expect(req.request.headers.get('Authorization')).toBe('Bearer fresh-token');
    req.flush([]);
    await result;
  });

  it('never sends tokens to other origins or assets', () => {
    for (const url of ['https://example.org/api/events', '/assets/file.json']) {
      TestBed.inject(HttpClient).get(url).subscribe();
      const req = TestBed.inject(HttpTestingController).expectOne(url);
      expect(req.request.headers.has('Authorization')).toBe(false);
      req.flush({});
    }
    expect(accessToken).not.toHaveBeenCalled();
  });
});
