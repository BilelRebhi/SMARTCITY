import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { MobilityAuthService, MobilityRole } from '../services/mobility-auth.service';

export const mobilityRoleGuard: CanActivateFn = (route, _state) => {
  const auth = inject(MobilityAuthService);
  const router = inject(Router);
  const allowed = (route.data['roles'] as MobilityRole[] | undefined) ?? [];

  if (!auth.isAuthenticated) {
    auth.loginDemoForRole(allowed[0] ?? 'citizen');
    return true;
  }
  if (allowed.length && !allowed.includes(auth.role as MobilityRole)) {
    return router.createUrlTree([auth.homePath]);
  }
  return true;
};
