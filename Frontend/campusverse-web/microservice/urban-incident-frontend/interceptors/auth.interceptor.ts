import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';

import { AuthService } from '../services/auth.service';

/**
 * Attaches the signed-in role as a Bearer token on Urban Incident API calls.
 * In demo mode it is a placeholder (`demo-<ROLE>`); when Keycloak is enabled
 * on the backend (app.security.enabled=true), replace it with the real JWT
 * from Keycloak (issuer http://localhost:8089/realms/SmartCityRealm) ÔÇö
 * the backend @PreAuthorize role checks then enforce the same rules.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith('/api/')) return next(req);
  const auth = inject(AuthService);
  const session = auth.session();
  if (!session) return next(req);
  return next(req.clone({
    setHeaders: { Authorization: `Bearer demo-${session.keycloakRole}` }
  }));
};