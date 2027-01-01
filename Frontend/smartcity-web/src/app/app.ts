import { visibleModules } from './navigation';
import { AuthService } from './auth';
import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App { readonly auth = inject(AuthService);
 readonly links=()=>visibleModules(this.auth);
 readonly roleLabel=()=>this.auth.roles()[0]?.toLowerCase().replaceAll('_',' ') || 'Pending'; }
