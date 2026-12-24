import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { MobilityAuthService } from './services/mobility-auth.service';

interface NavItem { path: string; label: string; icon: string; }

interface RoleData {
  roleKey: string;
  roleLabel: string;
  roleTag: string;
  basePath: string;
  accent: string;
  nav: NavItem[];
}

@Component({
  selector: 'app-smart-mobility-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './mobility-shell.html',
  styleUrls: ['./mobility-shell.css']
})
export class SmartMobilityLayout implements OnInit {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  readonly auth = inject(MobilityAuthService);

  readonly data = signal<RoleData>({ roleKey: '', roleLabel: '', roleTag: '', basePath: '', accent: '', nav: [] });
  readonly menuOpen = signal(false);
  readonly currentLabel = signal('Smart Mobility');

  ngOnInit(): void {
    this.route.data.subscribe(d => this.data.set(d as unknown as RoleData));
    this.updateTitle();
    this.router.events.pipe(filter(e => e instanceof NavigationEnd)).subscribe(() => {
      this.updateTitle();
      this.menuOpen.set(false);
    });
  }

  logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/mobility/login');
  }

  private updateTitle(): void {
    const url = this.router.url;
    const item = this.data().nav.find(n => url.includes('/' + n.path));
    this.currentLabel.set(item ? item.label : this.data().roleLabel);
  }
}
