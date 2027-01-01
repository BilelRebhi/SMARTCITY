import { allowRoles } from '../../auth';
import { Routes } from '@angular/router';
import { MunicipalLayoutComponent } from './municipal-layout';
import { ApplicationComponent } from './pages/application/application';
import { CatalogueComponent } from './pages/catalogue/catalogue';
import { CitizenPortalComponent } from './pages/citizen-portal/citizen-portal';
import { EmployeeDeskComponent } from './pages/employee-desk/employee-desk';
import { StatisticsComponent } from './pages/statistics/statistics';
import { TrackingComponent } from './pages/tracking/tracking';

export const MUNICIPAL_ROUTES: Routes = [
  {
    path: '',
    component: MunicipalLayoutComponent,
    children: [
      { path: '', component: CatalogueComponent, title: 'Municipal Services | SmartCity' },
      { path: 'apply', canActivate: [allowRoles('ADMIN', 'CITIZEN')], component: ApplicationComponent, title: 'Apply for Municipal Service | SmartCity' },
      { path: 'apply/:serviceId', canActivate: [allowRoles('ADMIN', 'CITIZEN')], component: ApplicationComponent, title: 'Apply for Municipal Service | SmartCity' },
      { path: 'track', component: TrackingComponent, title: 'Track Municipal Request | SmartCity' },
      { path: 'track/:id', component: TrackingComponent, title: 'Track Municipal Request | SmartCity' },
      { path: 'portal', canActivate: [allowRoles('ADMIN', 'CITIZEN')], component: CitizenPortalComponent, title: 'Citizen Portal | SmartCity' },
      { path: 'employee', canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')], component: EmployeeDeskComponent, title: 'Employee Validation Desk | SmartCity' },
      { path: 'statistics', canActivate: [allowRoles('ADMIN', 'MUNICIPAL_AGENT')], component: StatisticsComponent, title: 'Municipal Statistics | SmartCity' }
    ]
  }
];
