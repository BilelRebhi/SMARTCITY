import { requireLogin, allowRoles, homeRedirect, profiles } from './auth';
import { Routes } from '@angular/router';
import { Home } from './pages/home/home';

/**
 * Each microservice owner adds ONE line here pointing to their feature folder:
 *   { path: 'spaces', canActivate: [requireLogin, allowRoles('ADMIN', 'CITIZEN', 'MUNICIPAL_AGENT')], loadChildren: () => import('./features/spaces/spaces.routes').then(m => m.SPACES_ROUTES) },
 */
export const routes: Routes = [
  ...['', ...Object.values(profiles), 'pending'].map(path => ({
    path, pathMatch: 'full' as const, component: Home, canActivate: [homeRedirect], title: 'CampusVerse'
  })),

  // MS4 - Events (isra)
  { path: 'events', canActivate: [requireLogin, allowRoles('ADMIN', 'CITIZEN', 'MUNICIPAL_AGENT')], loadChildren: () => import('./features/events/events.routes').then(m => m.EVENTS_ROUTES) },

  // Municipal Services (Bilel)
  { path: 'municipal', canActivate: [requireLogin, allowRoles('ADMIN', 'CITIZEN', 'MUNICIPAL_AGENT')], loadChildren: () => import('./features/municipal/municipal.routes').then(m => m.MUNICIPAL_ROUTES) },

  { path: 'urban-incident', canActivate: [requireLogin, allowRoles('ADMIN', 'CITIZEN', 'MUNICIPAL_AGENT', 'TECHNICIAN')], loadChildren: () => import('./features/urban-incident/urban-incident.routes').then(m => m.URBAN_INCIDENT_ROUTES) },
  { path: 'mobility', canActivate: [requireLogin, allowRoles('ADMIN', 'CITIZEN', 'MUNICIPAL_AGENT', 'TECHNICIAN')], loadChildren: () => import('./features/smart-mobility/smart-mobility.routes').then(m => m.SMART_MOBILITY_ROUTES) },
  { path: '**', redirectTo: '' }
];
