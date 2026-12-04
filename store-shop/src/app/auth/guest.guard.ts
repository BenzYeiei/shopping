import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { keycloak } from './keycloak';

export const guestGuard = () => {
  const router = inject(Router);
  if (keycloak.authenticated) {
    router.navigate(['/']);
    return false;
  }
  return true;
};
