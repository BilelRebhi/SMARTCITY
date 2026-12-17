import { CitizenJourney } from './pages/citizen/journey';
import { Routes } from '@angular/router';
import { SmartMobilityLayout } from './smart-mobility-layout';
import { MobilityLogin }       from './pages/login/mobility-login';
import { CitizenDashboard }    from './pages/citizen/citizen-dashboard';
import { CitizenReport }       from './pages/citizen/citizen-report';
import { CitizenTraffic }      from './pages/citizen/citizen-traffic';
import { CitizenPlaces }       from './pages/citizen/citizen-places';
import { AgentDashboard }      from './pages/agent/agent-dashboard';
import { AdminDashboard }      from './pages/admin/admin-dashboard';
import { TechnicianDashboard } from './pages/technician/technician-dashboard';
import { Roads }               from './pages/roads/roads';
import { Traffic }             from './pages/traffic/traffic';
import { Places }              from './pages/places/places';
import { MobilityRoutes }      from './pages/routes/routes';
import { mobilityRoleGuard }   from './guards/mobility-role.guard';

export const SMART_MOBILITY_ROUTES: Routes = [

  // ── Login ────────────────────────────────────────────────────
  { path: 'login', component: MobilityLogin, title: 'Sign in | Smart Mobility' },

  // ── Citizen ──────────────────────────────────────────────────
  {
    path: 'citizen',
    component: SmartMobilityLayout,
    canActivate: [mobilityRoleGuard],
    data: {
      roles: ['citizen'],
      roleKey: 'citizen',
      roleLabel: 'Citizen',
      roleTag: 'Navigate & Discover',
      basePath: '/mobility/citizen',
      accent: 'linear-gradient(135deg,#0ea5e9,#38d9e0)',
      nav: [
        { path: 'dashboard', label: 'Dashboard',         icon: '🏠' },
        { path: 'routes',    label: 'Plan Route',        icon: '🗺️' },
        { path: 'inclusive', label: 'Inclusive Mode', icon: '♿' },
        { path: 'traffic',   label: 'Traffic Info',      icon: '🚦' },
        { path: 'places',    label: 'Accessible Places', icon: '♿' },
        { path: 'feedbacks', label: 'My Feedbacks', icon: '⭐' },
        { path: 'notifications', label: 'Notifications', icon: '🔔' },
      ]
    },
    children: [
      { path: '',          redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: CitizenDashboard, title: 'Dashboard | Citizen' },
      { path: 'report',    component: CitizenReport,    title: 'Report | Citizen' },
      { path: 'traffic',   component: CitizenTraffic,   title: 'Traffic | Citizen' },
      { path: 'places',    component: CitizenPlaces,    title: 'Places | Citizen' },
      { path: 'routes',    component: CitizenJourney, title: 'Plan Route | Citizen' },
      { path: 'inclusive', component: CitizenJourney, title: 'Inclusive Mode | Citizen' },
      { path: 'feedbacks', component: CitizenJourney, title: 'My Feedbacks | Citizen' },
      { path: 'notifications', component: CitizenJourney, title: 'Notifications | Citizen' },
    ]
  },

  // ── Agent ─────────────────────────────────────────────────────
  {
    path: 'agent',
    component: SmartMobilityLayout,
    canActivate: [mobilityRoleGuard],
    data: {
      roles: ['agent'],
      roleKey: 'agent',
      roleLabel: 'Municipality Agent',
      roleTag: 'Monitor & Update',
      basePath: '/mobility/agent',
      accent: 'linear-gradient(135deg,#0fb5ba,#1fbf8f)',
      nav: [
        { path: 'dashboard', label: 'Dashboard',      icon: '📊' },
        { path: 'roads',     label: 'Road Segments',  icon: '🛣️' },
        { path: 'traffic',   label: 'Traffic',        icon: '🚦' },
      ]
    },
    children: [
      { path: '',          redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: AgentDashboard, title: 'Dashboard | Agent' },
      { path: 'roads',     component: Roads,          title: 'Roads | Agent' },
      { path: 'traffic',   component: Traffic,        title: 'Traffic | Agent' },
    ]
  },

  // ── Admin ─────────────────────────────────────────────────────
  {
    path: 'admin',
    component: SmartMobilityLayout,
    canActivate: [mobilityRoleGuard],
    data: {
      roles: ['admin'],
      roleKey: 'admin',
      roleLabel: 'Administrator',
      roleTag: 'Organize & Plan',
      basePath: '/mobility/admin',
      accent: 'linear-gradient(135deg,#2f83b8,#7c5cff)',
      nav: [
        { path: 'dashboard', label: 'Dashboard',         icon: '🏛️' },
        { path: 'places',    label: 'Accessible Places', icon: '♿' },
        { path: 'routes',    label: 'Routes',            icon: '🗺️' },
        { path: 'roads',     label: 'Road Segments',     icon: '🛣️' },
      ]
    },
    children: [
      { path: '',          redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: AdminDashboard,  title: 'Dashboard | Admin' },
      { path: 'places',    component: Places,          title: 'Places | Admin' },
      { path: 'routes',    component: MobilityRoutes,  title: 'Routes | Admin' },
      { path: 'roads',     component: Roads,           title: 'Roads | Admin' },
    ]
  },

  // ── Technician ────────────────────────────────────────────────
  {
    path: 'technician',
    component: SmartMobilityLayout,
    canActivate: [mobilityRoleGuard],
    data: {
      roles: ['technician'],
      roleKey: 'technician',
      roleLabel: 'Field Technician',
      roleTag: 'Report & Update',
      basePath: '/mobility/technician',
      accent: 'linear-gradient(135deg,#ff8a3d,#ffb020)',
      nav: [
        { path: 'dashboard', label: 'Dashboard',         icon: '🔧' },
        { path: 'traffic',   label: 'Traffic Conditions',icon: '🚦' },
        { path: 'roads',     label: 'Road Status',       icon: '🛣️' },
      ]
    },
    children: [
      { path: '',          redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: TechnicianDashboard, title: 'Dashboard | Technician' },
      { path: 'traffic',   component: Traffic,            title: 'Traffic | Technician' },
      { path: 'roads',     component: Roads,              title: 'Roads | Technician' },
    ]
  },

  // ── Default redirect to login ─────────────────────────────────
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: '**', redirectTo: 'login' }
];
