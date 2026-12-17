import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    <h1>Welcome to CampusVerse</h1>
    <p class="muted">The smart university platform: rooms, clubs, events, equipment and lost &amp; found.</p>

    <div class="tiles">
      <!-- Each microservice owner adds a tile for their feature -->
      <a class="card tile" routerLink="/events">
        <h2>Events</h2>
        <p class="muted">Browse campus events, register, and manage your own events.</p>
      </a>
      <a class="card tile" routerLink="/municipal">
        <h2>Municipal Services</h2>
        <p class="muted">Browse service catalogue, submit online applications, and track processing status.</p>
      </a>
      <a class="card tile" routerLink="/mobility/login">
        <h2>Smart Mobility</h2>
        <p class="muted">Real-time traffic, accessible places, inclusive navigation and route planning.</p>
      </a>
      <a class="card tile" routerLink="/urban-incident">
        <h2>Urban Incidents</h2>
        <p class="muted">Report road issues, track interventions and get real-time city alerts.</p>
      </a>
    </div>
  `,
  styles: `
    .tiles { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 1rem; margin-top: 1.5rem; }
    .tile { text-decoration: none; color: inherit; }
    .tile:hover { border-color: var(--primary); }
    .tile h2 { margin-top: 0; }
  `
})
export class Home {}