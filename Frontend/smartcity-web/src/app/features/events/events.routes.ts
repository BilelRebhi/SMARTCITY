import { allowRoles } from '../../auth';
import { Routes } from '@angular/router';

import { EventList } from './pages/event-list/event-list';
import { EventDetail } from './pages/event-detail/event-detail';
import { EventForm } from './pages/event-form/event-form';

/** Routes of the Events feature (MS4), mounted under /events in app.routes.ts */
export const EVENTS_ROUTES: Routes = [
  { path: '', component: EventList, title: 'Events | SmartCity' },
  { path: 'new', canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')], component: EventForm, title: 'New event | SmartCity' },
  { path: ':id', component: EventDetail, title: 'Event | SmartCity' },
  { path: ':id/edit', canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')], component: EventForm, title: 'Edit event | SmartCity' }
];
