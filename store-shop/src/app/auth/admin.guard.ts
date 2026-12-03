import { inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';

export const adminGuard = () => {
  const router = inject(Router);
  const authService = inject(AuthService);
  const platformId = inject(PLATFORM_ID);

  if (!isPlatformBrowser(platformId)) return true;

  if (!localStorage.getItem('token')) {
    router.navigate(['/sign-in']);
    return false;
  }

  if (!authService.isSuperAdmin()) {
    router.navigate(['/']);
    return false;
  }

  return true;
};
