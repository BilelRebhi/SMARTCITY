import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';

import { AppNotification } from '../../models/urban-incident.model';
import { AdminApiService } from '../../services/admin-api.service';
import { AgentApiService } from '../../services/agent-api.service';
import { AuthService } from '../../services/auth.service';
import { CitizenApiService } from '../../services/citizen-api.service';
import { TechnicianApiService } from '../../services/technician-api.service';
import { PushService } from '../../services/push.service';
import { UiIcon } from '../ui-icon/ui-icon';
import { CityPulseBg } from '../city-pulse-bg/city-pulse-bg';

export interface RoleNavItem {
  path: string;
  label: string;
  icon: string;
}

interface RoleData {
  roleKey: string;
  roleLabel: string;
  roleTag: string;
  basePath: string;
  accent: string;
  nav: RoleNavItem[];
}

/**
 * Full-height dashboard shell for ONE actor (citizen, agent, admin or technician).
 * The sidebar menu comes from the route data; the signed-in Keycloak role
 * (see AuthService) is displayed at the bottom with a logout action.
 * There is deliberately NO free "switch workspace" anymore: the role guard
 * only lets each signed-in role open its own dashboard.
 */
@Component({
  selector: 'ui-role-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe, UiIcon, CityPulseBg],
  templateUrl: './role-layout.html',
  styleUrl: './role-layout.css'
})
export class RoleLayout implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly citizenApi = inject(CitizenApiService);
  private readonly agentApi = inject(AgentApiService);
  private readonly adminApi = inject(AdminApiService);
  private readonly technicianApi = inject(TechnicianApiService);
  readonly push = inject(PushService);
  readonly pushMsg = signal<string | null>(null);

  async enablePush(): Promise<void> {
    const ok = await this.push.enable();
    this.pushMsg.set(ok ? 'Push notifications enabled on this device ✓' : 'Notifications not enabled on this device.');
    this.loadNotifications();
  }

  readonly data = signal<RoleData>({ roleKey: '', roleLabel: '', roleTag: '', basePath: '', accent: '', nav: [] });
  readonly notifications = signal<AppNotification[]>([]);
  readonly notifOpen = signal(false);
  readonly menuOpen = signal(false);
  readonly collapsed = signal(false);
  readonly currentLabel = signal('');
  readonly searchTerm = signal('');
  readonly searchResults = signal<any[]>([]);
  readonly searchOpen = signal(false);

  readonly session = this.auth.session;

  ngOnInit(): void {
    this.route.data.subscribe(d => this.data.set(d as unknown as RoleData));
    this.router.events.pipe(filter(e => e instanceof NavigationEnd)).subscribe(() => {
      this.updateTitle();
      this.menuOpen.set(false);
    });
    this.updateTitle();
    this.loadNotifications();
    // Keep the backend subscription fresh after every restart (H2 is in-memory).
    void this.push.resync();
    if (this.push.isIOS && !this.push.isStandalone) {
      this.pushMsg.set('iPhone: ajoutez cette page à l’écran d’accueil (Partager → Sur l’écran d’accueil), rouvrez l’icône, puis Enable notifications.');
    }
  }

  get unreadCount(): number {
    return this.notifications().filter(n => !n.isRead).length;
  }

  initials(name: string): string {
    return (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  }

  logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/urban-incident/login');
  }

  toggleMenu(): void {
    this.menuOpen.update(v => !v);
  }

  toggleCollapse(): void {
    this.collapsed.update(v => !v);
  }

  /** Global search over incidents (server-filtered client-side on the full list). */
  onSearch(term: string): void {
    this.searchTerm.set(term);
    this.searchOpen.set(term.trim().length >= 2);
    if (term.trim().length < 2) {
      this.searchResults.set([]);
      return;
    }
    const q = term.trim().toLowerCase();
    this.citizenApi.getCityIncidents().subscribe({
      next: list => this.searchResults.set(list.filter(i =>
        (i.title || '').toLowerCase().includes(q) ||
        (i.description || '').toLowerCase().includes(q) ||
        (i.category || '').toLowerCase().includes(q) ||
        String(i.id) === q).slice(0, 8)),
      error: () => this.searchResults.set([])
    });
  }

  openSearchResult(incident: any): void {
    this.searchOpen.set(false);
    this.searchTerm.set('');
    this.openNotification({ incidentId: incident.id } as AppNotification);
  }

  toggleNotifications(): void {
    this.notifOpen.update(v => !v);
    if (this.notifOpen()) this.loadNotifications();
  }

  private updateTitle(): void {
    const url = this.router.url;
    const item = this.data().nav.find(n => url.includes('/' + n.path));
    if (url.includes('/track/')) this.currentLabel.set('Track Status');
    else if (url.includes('/review/')) this.currentLabel.set('Review & Validate');
    else if (url.includes('/intervention/')) this.currentLabel.set('Intervention');
    else this.currentLabel.set(item ? item.label : this.data().roleLabel);
  }

  /** Each role reads its notifications through its OWN api service. */
  private loadNotifications(): void {
    const role = this.data().roleKey;
    const request =
      role === 'agent' ? this.agentApi.getNotifications() :
      role === 'admin' ? this.adminApi.getNotifications() :
      role === 'technician' ? this.technicianApi.getNotifications(this.technicianApi.activeTechnicianId()) :
      this.citizenApi.getNotifications();
    request.subscribe({
      next: list => this.notifications.set([...list].sort((a, b) => +new Date(b.createdAt) - +new Date(a.createdAt))),
      error: () => this.notifications.set([])
    });
  }

  /** Notifications open the related incident (in the signed-in role's workspace). */
  openNotification(notification: AppNotification): void {
    this.markRead(notification);
    this.notifOpen.set(false);
    const id = notification.incidentId;
    if (!id) return;
    const role = this.data().roleKey;
    if (role === 'citizen') this.router.navigate(['/urban-incident/citizen/track', id]);
    else if (role === 'agent') this.router.navigate(['/urban-incident/agent/review', id]);
    else if (role === 'admin') this.router.navigateByUrl('/urban-incident/admin/work-orders');
    else this.router.navigateByUrl('/urban-incident/technician/work-orders');
  }

  markRead(notification: AppNotification): void {
    if (notification.isRead) return;
    const role = this.data().roleKey;
    const request =
      role === 'agent' ? this.agentApi.markNotificationRead(notification.id) :
      role === 'admin' ? this.adminApi.markNotificationRead(notification.id) :
      role === 'technician' ? this.technicianApi.markNotificationRead(notification.id) :
      this.citizenApi.markNotificationRead(notification.id);
    request.subscribe({
      next: () => this.notifications.update(list => list.map(n => n.id === notification.id ? { ...n, isRead: true } : n)),
      error: () => { notification.isRead = true; }
    });
  }
}
