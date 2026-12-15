import { Routes } from '@angular/router';
import { Home } from './pages/home/home';

/**
 * Each microservice owner adds ONE line here pointing to their feature folder:
 *   { path: 'spaces', loadChildren: () => import('./features/spaces/spaces.routes').then(m => m.SPACES_ROUTES) },
 */
export const routes: Routes = [
  { path: '', component: Home, title: 'CampusVerse' },

  // MS4 - Events (isra)
  { path: 'events', loadChildren: () => import('./features/events/events.routes').then(m => m.EVENTS_ROUTES) },

  // Municipal Services (Bilel)
  { path: 'municipal', loadChildren: () => import('./features/municipal/municipal.routes').then(m => m.MUNICIPAL_ROUTES) },

  // MS3 - Smart Mobility & Inclusive Navigation
  { path: 'mobility', loadChildren: () => import('./features/smart-mobility/smart-mobility.routes').then(m => m.SMART_MOBILITY_ROUTES) },

  // MS2 - Urban Incident (Sarah)
  { path: 'urban-incident', loadChildren: () => import('./features/urban-incident/urban-incident.routes').then(m => m.URBAN_INCIDENT_ROUTES) },

  { path: '**', redirectTo: '' }
];