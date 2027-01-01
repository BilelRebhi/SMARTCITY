import { AuthService } from '../../auth';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MunicipalServiceApi } from './services/municipal.service';

@Component({
  selector: 'app-municipal-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="municipal-shell">
      @if (welcomeMessage) {
        <div class="config-banner card">
          <span><strong>Config Server:</strong> {{ welcomeMessage }}</span>
          <button type="button" class="btn outline small" (click)="loadWelcome()">Refresh</button>
        </div>
      }
      <nav class="subnav card">
        <a routerLink="/municipal" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
          Service Catalogue
        </a>
        <a [hidden]="!auth.citizen()" routerLink="/municipal/apply" routerLinkActive="active">
          Apply Online
        </a>
        <a routerLink="/municipal/track" routerLinkActive="active">
          Track Request
        </a>
        <a [hidden]="!auth.citizen()" routerLink="/municipal/portal" routerLinkActive="active">
          My requests
        </a>
        <a [hidden]="!auth.staff()" routerLink="/municipal/employee" routerLinkActive="active">
          Review requests
        </a>
        <a [hidden]="!auth.staff()" routerLink="/municipal/statistics" routerLinkActive="active">
          Statistics
        </a>
      </nav>
      <router-outlet />
    </div>
  `,
  styles: `
    .config-banner {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 1rem;
      padding: 0.55rem 1rem;
      margin-bottom: 0.75rem;
      font-size: 0.88rem;
      border-left: 4px solid var(--primary);
    }
    .subnav {
      display: flex;
      gap: 0.5rem;
      flex-wrap: wrap;
      padding: 0.65rem 1rem;
      margin-bottom: 1.5rem;
    }
    .subnav a {
      text-decoration: none;
      color: var(--text);
      padding: 0.4rem 0.85rem;
      border-radius: 6px;
      font-size: 0.9rem;
      font-weight: 500;
      transition: background 0.15s, color 0.15s;
    }
    .subnav a:hover {
      background: var(--bg);
    }
    .subnav a.active {
      background: var(--primary);
      color: #fff;
    }
  `
})
export class MunicipalLayoutComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(MunicipalServiceApi);
  private readonly cd = inject(ChangeDetectorRef);

  welcomeMessage = '';

  ngOnInit(): void {
    this.loadWelcome();
  }

  loadWelcome(): void {
    this.api.getWelcomeMessage().subscribe({
      next: (msg) => {
        this.welcomeMessage = msg;
        this.cd.markForCheck();
      },
      error: () => {
        this.welcomeMessage = '';
        this.cd.markForCheck();
      }
    });
  }
}
