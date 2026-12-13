import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';

import { AppNotification, DEMO_CITIZEN_ID } from '../../models/urban-incident.model';
import { UrbanIncidentService } from '../../services/urban-incident.service';
import { UiIcon } from '../ui-icon/ui-icon';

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
 * One sidebar dashboard layout, reused for every actor.
 * The route `data` of each role section (see urban-incident.routes.ts)
 * provides the role label and its own sidebar navigation items,
 * so e.g. the Citizen sidebar shows Report Incident / My Reports / Track Status.
 */
@Component({
  selector: 'ui-role-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe, UiIcon],
  templateUrl: './role-layout.html',
  styleUrl: './role-layout.css'
})
export class RoleLayout implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly service = inject(UrbanIncidentService);

  readonly data = signal<RoleData>({ roleKey: '', roleLabel: '', roleTag: '', basePath: '', accent: '', nav: [] });
  readonly notifications = signal<AppNotification[]>([]);
  readonly notifOpen = signal(false);
  readonly currentLabel = signal('');

  readonly otherRoles = [
    { label: 'Citizen', path: '/urban-incident/citizen/dashboard' },
    { label: 'Municipality Agent', path: '/urban-incident/agent/dashboard' },
    { label: 'Municipality Responsible', path: '/urban-incident/admin/dashboard' },
    { label: 'Technician', path: '/urban-incident/technician/dashboard' }
  ];

  ngOnInit(): void {
    this.route.data.subscribe(d => this.data.set(d as unknown as RoleData));
    this.router.events.pipe(filter(e => e instanceof NavigationEnd)).subscribe(() => this.updateTitle());
    this.updateTitle();
    this.loadNotifications();
  }

  get unreadCount(): number {
    return this.notifications().filter(n => !n.isRead).length;
  }

  private updateTitle(): void {
    const url = this.router.url;
    const item = this.data().nav.find(n => url.includes('/' + n.path));
    if (url.includes('/track/')) this.currentLabel.set('Track Status');
    else if (url.includes('/review/')) this.currentLabel.set('Review & Validate');
    else if (url.includes('/intervention/')) this.currentLabel.set('Intervention');
    else this.currentLabel.set(item ? item.label : this.data().roleLabel);
  }

  private loadNotifications(): void {
    const role = this.data().roleKey;
    const request = role === 'agent' || role === 'admin'
      ? this.service.getAllNotifications()
      : this.service.getNotificationsForRecipient(
          role === 'technician' ? this.service.selectedTechnicianId() : DEMO_CITIZEN_ID);
    request.subscribe({
      next: list => this.notifications.set([...list].sort((a, b) => +new Date(b.createdAt) - +new Date(a.createdAt))),
      error: () => this.notifications.set([])
    });
  }

  toggleNotifications(): void {
    this.notifOpen.update(v => !v);
    if (this.notifOpen()) this.loadNotifications();
  }

  markRead(notification: AppNotification): void {
    if (notification.isRead) return;
    this.service.markNotificationRead(notification.id).subscribe({
      next: () => this.notifications.update(list => list.map(n => n.id === notification.id ? { ...n, isRead: true } : n)),
      error: () => { /* keep UI optimistic */ notification.isRead = true; }
    });
  }
}
