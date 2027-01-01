import {TestBed} from '@angular/core/testing';
import {provideHttpClient} from '@angular/common/http';
import {provideHttpClientTesting,HttpTestingController} from '@angular/common/http/testing';
import {provideRouter, Router} from '@angular/router';
import {RouterTestingHarness} from '@angular/router/testing';
import {AuthService} from './auth';
import {routes} from './app.routes';
import {visibleModules} from './navigation';

describe('City workspaces',()=>{
 beforeEach(()=>{
 TestBed.configureTestingModule({providers:[provideRouter(routes),provideHttpClient(),provideHttpClientTesting()]});
 const auth=TestBed.inject(AuthService);
 auth.username.set('sarah');auth.roles.set(['MUNICIPAL_AGENT']);
 });
 it.each(['mobility','urban-incident'])('uses the agent dashboard for %s without a demo login',async feature=>{
 const harness=await RouterTestingHarness.create();
 await harness.navigateByUrl('/'+feature);
 expect(TestBed.inject(Router).url).toBe('/'+feature+'/agent/dashboard');
 await harness.navigateByUrl('/'+feature+'/admin/dashboard');
 expect(TestBed.inject(Router).url).toBe('/'+feature+'/agent/dashboard');
 });
 it('shows facility data and available times',async()=>{
 const harness=await RouterTestingHarness.create('/smart-places');
 const http=TestBed.inject(HttpTestingController);
 http.expectOne('/api/smartPlaces/facilities').flush([{id:2,name:'Centre',type:'LIBRARY'}]);
 http.expectOne('/api/smartPlaces/activities/upcoming').flush([]);
 harness.detectChanges();
 http.expectOne('/api/smartPlaces/reviews/facility/2/average').flush({facilityId:2,averageRating:null,totalReviews:0});
 expect(harness.routeNativeElement?.textContent).toContain('Centre');
 harness.routeNativeElement?.querySelector('article button')?.dispatchEvent(new Event('click'));
 http.expectOne('/api/smartPlaces/slots/facility/2/available').flush([]);
 http.verify();
 });
 it('limits technician navigation and keeps pending accounts out',()=>{
 const auth=TestBed.inject(AuthService);
 auth.roles.set(['TECHNICIAN']);
 expect(visibleModules(auth).map(m=>m.path)).toEqual(['urban-incident','mobility','citizen-participation']);
 auth.roles.set([]);expect(visibleModules(auth)).toEqual([]);
 });
});
