import { Routes } from '@angular/router';
import { allowRoles } from '../../auth';
export const SMART_PLACES_ROUTES: Routes = [
  {
    path: 'manage/statistics',
    canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')],
    title: 'Smart Places statistics | SmartCity',
    loadComponent: () => import('./pages/statistics/statistics').then(m => m.Statistics),
  },
  {
    path: 'my-reviews',
    canActivate: [allowRoles('CITIZEN')],
    title: 'My reviews | SmartCity',
    loadComponent: () => import('./pages/my-reviews/my-reviews').then(m => m.MyReviews),
  },
  {
    path: 'my-registrations',
    canActivate: [allowRoles('CITIZEN')],
    title: 'My activity registrations | SmartCity',
    loadComponent: () => import('./pages/my-registrations/my-registrations').then(m => m.MyRegistrations),
  },
  {
    path: 'my-reservations',
    canActivate: [allowRoles('CITIZEN')],
    title: 'My reservations | SmartCity',
    loadComponent: () => import('./pages/my-reservations/my-reservations').then(m => m.MyReservations),
  },
  {
    path: 'manage/activities/:activityId/participants',
    canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')],
    title: 'Activity participants | SmartCity',
    loadComponent: () =>
      import('./pages/activity-participants/activity-participants').then(
        (m) => m.ActivityParticipants,
      ),
  },
  {
    path: 'activities',
    title: 'Upcoming activities | SmartCity',
    loadComponent: () =>
      import('./pages/activity-catalogue/activity-catalogue').then((m) => m.ActivityCatalogue),
  },
  {
    path: 'activities/:id',
    title: 'Activity details | SmartCity',
    loadComponent: () =>
      import('./pages/activity-detail/activity-detail').then((m) => m.ActivityDetail),
  },
  {
    path: 'manage/activities',
    canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')],
    title: 'Manage activities | SmartCity',
    loadComponent: () =>
      import('./pages/activity-management/activity-management').then((m) => m.ActivityManagement),
  },
  {
    path: 'manage/reservations',
    canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')],
    title: 'Manage reservations | SmartCity',
    loadComponent: () =>
      import('./pages/reservation-management/reservation-management').then(
        (m) => m.ReservationManagement,
      ),
  },
  {
    path: 'manage/facilities/:facilityId/slots',
    canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')],
    title: 'Manage availability | SmartCity',
    loadComponent: () =>
      import('./pages/slot-management/slot-management').then((m) => m.SlotManagement),
  },
  {
    path: 'manage/facilities',
    canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')],
    title: 'Manage facilities | SmartCity',
    loadComponent: () =>
      import('./pages/facility-management/facility-management').then((m) => m.FacilityManagement),
  },
  {
    path: '',
    title: 'Smart Places | SmartCity',
    loadComponent: () => import('./pages/catalogue/catalogue').then((m) => m.Catalogue),
  },
  {
    path: 'facilities/:id',
    title: 'Facility details | SmartCity',
    loadComponent: () =>
      import('./pages/facility-detail/facility-detail').then((m) => m.FacilityDetail),
  },
];
