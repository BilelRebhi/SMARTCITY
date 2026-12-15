import { Component, OnInit, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';

interface NavItem { path: string; label: string; icon: string; }

const NAV: NavItem[] = [
  { path: 'roads',   label: 'Road Segments',    icon: '🛣️' },
  { path: 'traffic', label: 'Traffic',           icon: '🚦' },
  { path: 'places',  label: 'Accessible Places', icon: '♿' },
  { path: 'routes',  label: 'Routes',            icon: '🗺️' },
];

@Component({
  selector: 'app-smart-mobility-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './mobility-shell.html',
  styleUrls: ['./mobility-shell.css']
})
export class SmartMobilityLayout implements OnInit {
  private readonly router = inject(Router);

  readonly nav = NAV;
  readonly menuOpen = signal(false);
  readonly currentLabel = signal('Smart Mobility');

  /** Simulated session — replace with AuthService when Keycloak is wired */
  readonly user = signal({
    name: 'Mobility User',
    email: 'mobility@smartcity.tn',
    role: 'MS3 · Smart Mobility'
  });

  ngOnInit(): void {
    this.updateTitle();
    this.router.events.pipe(filter(e => e instanceof NavigationEnd)).subscribe(() => {
      this.updateTitle();
      this.menuOpen.set(false);
    });
  }

  initials(name: string): string {
    return (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
  }

  private updateTitle(): void {
    const url = this.router.url;
    const item = NAV.find(n => url.includes('/' + n.path));
    this.currentLabel.set(item ? item.label : 'Smart Mobility');
  }
}
