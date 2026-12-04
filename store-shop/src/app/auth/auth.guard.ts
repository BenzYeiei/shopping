import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { keycloak } from './keycloak';

export const authGuard = () => {
  const router = inject(Router);
  if (!keycloak.authenticated) {
    keycloak.login();
    return false;
  }
  return true;
};
