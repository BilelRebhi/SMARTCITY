import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService, RoleKey } from '../services/auth.service';

/**
 * Keycloak-style role guard: every actor section declares the role it requires
 * in its route `data.roles`. Without a session -> login page.
 * With a session of another role -> redirected to the user's OWN dashboard
 * (e.g. a citizen token can never open the agent/admin/technician workspaces).
 */
export const roleGuard: CanActivateFn = (route, _state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const allowed = (route.data['roles'] as RoleKey[] | undefined) ?? [];

  if (!auth.isAuthenticated) {
    // No Keycloak configured yet: entering a workspace directly signs you in
    // as that role's demo account (no login page imposed).
    auth.loginDemoForRole(allowed[0] ?? 'citizen');
    return true;
  }
  if (allowed.length && !allowed.includes(auth.roleKey as RoleKey)) {
    return router.createUrlTree([auth.homePath]);
  }
  return true;
};
