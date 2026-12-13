import { Routes } from '@angular/router';

/**
 * Focused demo app: Urban Incident only (Events/Municipal features remain in the
 * repo but are intentionally not routed/linked here).
 * Urban Incident (Sarah) — one sidebar dashboard per actor, access by Keycloak role:
 * citizen / agent / admin / technician (see features/urban-incident).
 */
export const routes: Routes = [
  { path: '', redirectTo: 'urban-incident', pathMatch: 'full' },

  { path: 'urban-incident', loadChildren: () => import('./features/urban-incident/urban-incident.routes').then(m => m.URBAN_INCIDENT_ROUTES) },

  { path: '**', redirectTo: '' }
];
