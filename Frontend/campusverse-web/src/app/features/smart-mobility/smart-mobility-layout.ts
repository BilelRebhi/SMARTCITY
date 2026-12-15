import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-smart-mobility-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="feature-layout">
      <nav class="side-nav">
        <h2>Smart Mobility</h2>
        <a routerLink="roads"   routerLinkActive="active">🛣️ Roads</a>
        <a routerLink="traffic" routerLinkActive="active">🚦 Traffic</a>
        <a routerLink="places"  routerLinkActive="active">♿ Places</a>
        <a routerLink="routes"  routerLinkActive="active">🗺️ Routes</a>
      </nav>
      <main class="feature-content">
        <router-outlet />
      </main>
    </div>
  `,
  styles: `
    .feature-layout { display: flex; gap: 0; min-height: calc(100vh - 60px); }
    .side-nav { width: 200px; min-width: 200px; padding: 1.5rem 1rem; border-right: 1px solid #e5e7eb; display: flex; flex-direction: column; gap: .25rem; }
    .side-nav h2 { font-size: .9rem; text-transform: uppercase; letter-spacing: .05em; color: #6b7280; margin-bottom: .75rem; }
    .side-nav a { padding: .5rem .75rem; border-radius: 6px; text-decoration: none; color: #374151; font-size: .95rem; }
    .side-nav a:hover { background: #f3f4f6; }
    .side-nav a.active { background: #eff6ff; color: #2563eb; font-weight: 600; }
    .feature-content { flex: 1; padding: 1.5rem 2rem; }
  `
})
export class SmartMobilityLayout {}
