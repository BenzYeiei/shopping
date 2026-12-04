import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';
import { keycloak } from './keycloak';

export const adminGuard = () => {
  const router = inject(Router);
  const authService = inject(AuthService);

  if (!keycloak.authenticated) {
    keycloak.login();
    return false;
  }
  if (!authService.isSuperAdmin()) {
    router.navigate(['/']);
    return false;
  }
  return true;
};
