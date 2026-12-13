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
      <a class="card tile" routerLink="/urban-incident">
        <h2>Urban Incident</h2>
        <p class="muted">Citizens report incidents, the municipality validates, organizes work orders and technicians repair — with a dashboard per actor.</p>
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
