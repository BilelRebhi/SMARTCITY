import { Routes } from '@angular/router';
import { SmartMobilityLayout } from './smart-mobility-layout';
import { Roads } from './pages/roads/roads';
import { Traffic } from './pages/traffic/traffic';
import { Places } from './pages/places/places';
import { MobilityRoutes } from './pages/routes/routes';

export const SMART_MOBILITY_ROUTES: Routes = [
  {
    path: '',
    component: SmartMobilityLayout,
    children: [
      { path: '', redirectTo: 'roads', pathMatch: 'full' },
      { path: 'roads',   component: Roads,           title: 'Roads | Smart Mobility' },
      { path: 'traffic', component: Traffic,          title: 'Traffic | Smart Mobility' },
      { path: 'places',  component: Places,           title: 'Places | Smart Mobility' },
      { path: 'routes',  component: MobilityRoutes,   title: 'Routes | Smart Mobility' },
    ]
  }
];
