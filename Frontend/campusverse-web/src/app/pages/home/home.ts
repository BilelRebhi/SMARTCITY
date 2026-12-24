import { AuthService } from '../../auth';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    @if (auth.username(); as name) {
      <h1>Welcome, {{ name }}</h1>
      @if (!auth.roles().length) {
        <p role="status">Access pending. Contact your municipality to activate your account.</p>
      } @else if (!auth.staff() && !auth.citizen()) {
        <p>Technician workspace · The interventions module is not connected yet.</p>
      } @else {
        <p class="muted">{{ auth.staff() ? 'Manage events and review municipal applications.' : 'Join events and request municipal services.' }}</p>
      }
    } @else {
    <h1>Welcome to CampusVerse</h1>
    <p class="muted">The smart university platform: rooms, clubs, events, equipment and lost &amp; found.</p>

    }
    @if (!auth.username() || auth.staff() || auth.citizen()) {
    <div class="tiles">
      <!-- Each microservice owner adds a tile for their feature -->
      <a class="card tile" routerLink="/events">
        <h2>Events</h2>
        <p class="muted">Browse events and view details.</p>
      </a>
      <a class="card tile" routerLink="/municipal">
        <h2>Municipal Services</h2>
        <p class="muted">Browse the service catalogue and track applications.</p>
      </a>
    </div>
    }
  `,
  styles: `
    .tiles { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 1rem; margin-top: 1.5rem; }
    .tile { text-decoration: none; color: inherit; }
    .tile:hover { border-color: var(--primary); }
    .tile h2 { margin-top: 0; }
  `
})
export class Home { readonly auth = inject(AuthService); }
