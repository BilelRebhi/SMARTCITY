import { Routes } from '@angular/router';

import { RoleLayout } from './components/role-layout/role-layout';
import { roleGuard } from './guards/role.guard';
import { UrbanHome } from './pages/home/urban-home';
import { UrbanLogin } from './pages/login/urban-login';
import { CityMap } from './pages/city-map/city-map';
import { CitizenDashboard } from './pages/citizen/citizen-dashboard/citizen-dashboard';
import { CitizenReport } from './pages/citizen/citizen-report/citizen-report';
import { CitizenMyReports } from './pages/citizen/citizen-my-reports/citizen-my-reports';
import { CitizenTrack } from './pages/citizen/citizen-track/citizen-track';
import { AgentDashboard } from './pages/agent/agent-dashboard/agent-dashboard';
import { AgentQueue } from './pages/agent/agent-queue/agent-queue';
import { AgentReview } from './pages/agent/agent-review/agent-review';
import { AdminDashboard } from './pages/admin/admin-dashboard/admin-dashboard';
import { AdminOrganize } from './pages/admin/admin-organize/admin-organize';
import { AdminWorkOrders } from './pages/admin/admin-work-orders/admin-work-orders';
import { AdminTechnicians } from './pages/admin/admin-technicians/admin-technicians';
import { AdminUrbanEvents } from './pages/admin/admin-urban-events/admin-urban-events';
import { AdminTwin } from './pages/admin/admin-twin/admin-twin';
import { AdminPredictive } from './pages/admin/admin-predictive/admin-predictive';
import { AdminMarketplace } from './pages/admin/admin-marketplace/admin-marketplace';
import { CompanyPortal } from './pages/company/company-portal/company-portal';
import { TechnicianDashboard } from './pages/technician/technician-dashboard/technician-dashboard';
import { TechnicianWorkOrders } from './pages/technician/technician-work-orders/technician-work-orders';
import { TechnicianIntervention } from './pages/technician/technician-intervention/technician-intervention';

/**
 * Urban Incident feature routes, mounted under /urban-incident.
 * Each actor gets its own dashboard guarded by the same sidebar layout:
 * the `data` of every role section drives the sidebar menu of that actor.
 */
export const URBAN_INCIDENT_ROUTES: Routes = [
  // Entry: UrbanHome redirects to the login page or to the signed-in role's dashboard.
  { path: '', component: UrbanHome, title: 'Urban Incident | Smart City' },
  { path: 'login', component: UrbanLogin, title: 'Sign in | Urban Incident' },
  // Public City Pulse map — no login required, no reporter names shown.
  { path: 'city', component: CityMap, title: 'City Pulse Map | Urban Incident' },

  // ---------------------------------------------------------------- CITIZEN
  {
    path: 'citizen',
    component: RoleLayout,
    canActivate: [roleGuard],
    data: {
      roles: ['citizen'],
      roleKey: 'citizen',
      roleLabel: 'Citizen',
      roleTag: 'Report incident',
      basePath: '/urban-incident/citizen',
      accent: 'linear-gradient(140deg,#00a8e8,#0fb5ba)',
      nav: [
        { path: 'dashboard', label: 'Dashboard', icon: 'grid' },
        { path: 'report', label: 'Report Incident', icon: 'pin' },
        { path: 'my-reports', label: 'My Reports & Tracking', icon: 'route' }
      ]
    },
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: CitizenDashboard, title: 'Citizen Dashboard | Urban Incident' },
      { path: 'report', component: CitizenReport, title: 'Report Incident | Urban Incident' },
      { path: 'my-reports', component: CitizenMyReports, title: 'My Reports | Urban Incident' },
      { path: 'track/:id', component: CitizenTrack, title: 'Track Incident | Urban Incident' }
    ]
  },

  // ---------------------------------------------------------------- AGENT
  {
    path: 'agent',
    component: RoleLayout,
    canActivate: [roleGuard],
    data: {
      roles: ['agent'],
      roleKey: 'agent',
      roleLabel: 'Municipality Agent',
      roleTag: 'Review & validate',
      basePath: '/urban-incident/agent',
      accent: 'linear-gradient(140deg,#0fb5ba,#1fbf8f)',
      nav: [
        { path: 'dashboard', label: 'Dashboard', icon: 'grid' },
        { path: 'queue', label: 'Review Queue', icon: 'check' }
      ]
    },
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: AgentDashboard, title: 'Agent Dashboard | Urban Incident' },
      { path: 'queue', component: AgentQueue, title: 'Review Queue | Urban Incident' },
      { path: 'review/:id', component: AgentReview, title: 'Review Incident | Urban Incident' }
    ]
  },

  // ---------------------------------------------------------------- ADMIN
  {
    path: 'admin',
    component: RoleLayout,
    canActivate: [roleGuard],
    data: {
      roles: ['admin'],
      roleKey: 'admin',
      roleLabel: 'Municipality Responsible',
      roleTag: 'Organize intervention · Admin',
      basePath: '/urban-incident/admin',
      accent: 'linear-gradient(140deg,#2f83b8,#7c5cff)',
      nav: [
        { path: 'dashboard', label: 'Dashboard', icon: 'grid' },
        { path: 'organize', label: 'Organize Intervention', icon: 'calendar' },
        { path: 'urban-events', label: 'Urban Events & Causes', icon: 'route' },
        { path: 'twin', label: 'Digital Twin Studio', icon: 'grid' },
        { path: 'predictive', label: 'Predictive Maintenance', icon: 'wrench' },
        { path: 'marketplace', label: 'Maintenance Marketplace', icon: 'clipboard' },
        { path: 'work-orders', label: 'Work Orders', icon: 'clipboard' },
        { path: 'technicians', label: 'Technicians', icon: 'users' }
      ]
    },
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: AdminDashboard, title: 'Admin Dashboard | Urban Incident' },
      { path: 'organize', component: AdminOrganize, title: 'Organize Intervention | Urban Incident' },
      { path: 'urban-events', component: AdminUrbanEvents, title: 'Urban Events & Root Causes | Urban Incident' },
      { path: 'twin', component: AdminTwin, title: 'Digital Twin & Simulation | Urban Incident' },
      { path: 'predictive', component: AdminPredictive, title: 'Predictive Maintenance | Urban Incident' },
      { path: 'marketplace', component: AdminMarketplace, title: 'Maintenance Marketplace | Urban Incident' },
      { path: 'work-orders', component: AdminWorkOrders, title: 'Work Orders | Urban Incident' },
      { path: 'technicians', component: AdminTechnicians, title: 'Technicians | Urban Incident' }
    ]
  },

  // ---------------------------------------------------------------- COMPANY PORTAL (external providers)
  {
    path: 'company',
    component: RoleLayout,
    canActivate: [roleGuard],
    data: {
      roles: ['company'],
      roleKey: 'company',
      roleLabel: 'External Company',
      roleTag: 'Bid & deliver maintenance',
      basePath: '/urban-incident/company',
      accent: 'linear-gradient(140deg,#0ea5e9,#6366f1)',
      nav: [
        { path: 'dashboard', label: 'Company Dashboard', icon: 'grid' },
        { path: 'requests', label: 'Available Requests', icon: 'clipboard' },
        { path: 'my-proposals', label: 'My Proposals', icon: 'check' }
      ]
    },
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: CompanyPortal, title: 'Company Portal | Urban Incident' },
      { path: 'requests', component: CompanyPortal, title: 'Available Requests | Urban Incident' },
      { path: 'my-proposals', component: CompanyPortal, title: 'My Proposals | Urban Incident' }
    ]
  },

  // ---------------------------------------------------------------- TECHNICIAN
  {
    path: 'technician',
    component: RoleLayout,
    canActivate: [roleGuard],
    data: {
      roles: ['technician'],
      roleKey: 'technician',
      roleLabel: 'Technician',
      roleTag: 'Execute & update',
      basePath: '/urban-incident/technician',
      accent: 'linear-gradient(140deg,#ff8a3d,#ffb020)',
      nav: [
        { path: 'dashboard', label: 'Dashboard', icon: 'grid' },
        { path: 'work-orders', label: 'My Work Orders', icon: 'wrench' }
      ]
    },
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: TechnicianDashboard, title: 'Technician Dashboard | Urban Incident' },
      { path: 'work-orders', component: TechnicianWorkOrders, title: 'My Work Orders | Urban Incident' },
      { path: 'intervention/:workOrderId', component: TechnicianIntervention, title: 'Intervention | Urban Incident' }
    ]
  }
];
