import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';
import { from, switchMap } from 'rxjs';

export const profiles = {
  ADMIN: 'admin', MUNICIPAL_AGENT: 'agent', TECHNICIAN: 'technician', CITIZEN: 'citizen'
} as const;
export type Role = keyof typeof profiles;
export const roleNames = Object.keys(profiles) as Role[];

const sessionHint = 'smartcity.signedIn';

function keycloakUrl() {
  if (location.hostname === 'localhost') {
    const mode = new URLSearchParams(location.search).get('keycloak');
    if (mode === 'personal' || mode === 'default') {
      localStorage.setItem('smartcity.keycloak', mode);
    }
    if (localStorage.getItem('smartcity.keycloak') === 'personal') {
      return 'http://localhost:8099';
    }
  }
  return 'http://localhost:8089';
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly client = new Keycloak({
    url: keycloakUrl(),
    realm: 'smart-city',
    clientId: 'smartcity-web'
  });
  readonly username = signal<string | null>(null);
  readonly error = signal('');
  readonly roles = signal<Role[]>([]);
  readonly dashboard = computed(() => {
    const primary = this.roles()[0];
    return primary ? '/' + profiles[primary] : '/pending';
  });
  readonly staff = computed(() => this.roles().some(r => r === 'ADMIN' || r === 'MUNICIPAL_AGENT'));
  readonly citizen = computed(() => this.roles().some(r => r === 'ADMIN' || r === 'CITIZEN'));

  get subject(){return this.client.tokenParsed?.sub;}
 get email():string{return this.client.tokenParsed?.['email'] || '';}
 get fullName():string{return this.client.tokenParsed?.['name'] || this.username() || '';}
 private ready = false;

  async init() {
    this.client.onAuthRefreshSuccess = () => this.readRoles();
    try {
      const signedIn = await this.client.init({
        pkceMethod: 'S256',
        flow: 'standard',
        checkLoginIframe: false,
        onLoad: sessionStorage.getItem(sessionHint) ? 'check-sso' : undefined
      });
      this.ready = true;

      if (signedIn) {
        this.readRoles();
        sessionStorage.setItem(sessionHint, '1');
        this.username.set(this.client.tokenParsed?.['preferred_username'] || 'My account');
      } else {
        sessionStorage.removeItem(sessionHint);
      }
    } catch {
      sessionStorage.removeItem(sessionHint);
      this.error.set('Sign-in failed. Check the Keycloak client and try again.');
    }
  }

  private readRoles() {
    this.roles.set(roleNames.filter(role => this.client.hasRealmRole(role)));
  }

  async login(path = '/') {
    if (!this.ready) {
      location.replace('/');
      return;
    }
    try {
      const target = new URL(path, location.origin);
      await this.client.login({ redirectUri: target.origin === location.origin ? target.href : location.origin + '/' });
    } catch {
      this.error.set('Could not start sign-in. Please try again.');
    }
  }

  async logout() {
    sessionStorage.removeItem(sessionHint);
    this.roles.set([]); this.username.set(null);
    try {
      await this.client.logout({ redirectUri: location.origin + '/' });
    } catch {
      location.replace('/');
    }
  }

  async accessToken(): Promise<string> {
    if (!this.username()) throw new Error('Sign-in required');
    try {
      await this.client.updateToken(30);
      if (!this.client.token) throw new Error('Missing access token');
      return this.client.token;
    } catch (error) {
      sessionStorage.removeItem(sessionHint);
      this.roles.set([]); this.username.set(null);
      this.client.clearToken();
      location.replace('/');
      throw error;
    }
  }
}

export const requireLogin: CanActivateFn = (_, state) => {
  const auth = inject(AuthService);
  if (auth.username()) return true;
  if (!auth.error()) void auth.login(state.url);
  return inject(Router).parseUrl('/');
};

export const homeRedirect: CanActivateFn = route => {
  const auth = inject(AuthService);
  const path = auth.username() ? auth.dashboard() : '/';
  return '/' + route.routeConfig?.path === path || inject(Router).parseUrl(path);
};

export const allowRoles = (...roles: Role[]): CanActivateFn => () => {
  const auth = inject(AuthService);
  return roles.some(role => auth.roles().includes(role)) || inject(Router).parseUrl(auth.dashboard());
};

export const apiToken: HttpInterceptorFn = (req, next) => {
  const url = new URL(req.url, location.origin);
  if (url.origin !== location.origin || !url.pathname.startsWith('/api/')) return next(req);
  return from(inject(AuthService).accessToken()).pipe(
    switchMap(token => next(req.clone({ setHeaders: { Authorization: 'Bearer ' + token } })))
  );
};
