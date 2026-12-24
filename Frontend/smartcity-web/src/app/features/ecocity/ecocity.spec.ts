import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { apiToken, AuthService } from '../../auth';
import { EcoCity } from './ecocity';

describe('EcoCity monitoring', () => {
  it('uses the shared bearer token on all dashboard requests and displays the results', async () => {
    TestBed.configureTestingModule({
      imports: [EcoCity],
      providers: [
        provideHttpClient(withInterceptors([apiToken])), provideHttpClientTesting(),
        { provide: AuthService, useValue: { accessToken: async () => 'test-token' } }
      ]
    });
    const fixture = TestBed.createComponent(EcoCity);
    const http = TestBed.inject(HttpTestingController);
    await Promise.resolve();
    const responses = {
      zones: [{ id: 1, name: 'North', district: 'Centre' }],
      'monitoring-stations': [{ id: 2, name: 'Park', zoneId: 1, status: 'ACTIVE' }],
      'pollution-alerts?status=OPEN': [{ id: 3, zoneId: 1, indicator: 'PM10', severity: 'HIGH' }]
    };
    for (const [path, data] of Object.entries(responses)) {
      const req = http.expectOne('/api/ecocity/' + path);
      expect(req.request.headers.get('Authorization')).toBe('Bearer test-token');
      req.flush(data);
    }
    http.verify();
    fixture.detectChanges();
    for (const label of ['North', 'Park', 'PM10']) {
      expect(fixture.nativeElement.textContent).toContain(label);
    }
  });
});