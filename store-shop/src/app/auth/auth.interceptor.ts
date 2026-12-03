import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { Router } from '@angular/router';
import { catchError, EMPTY, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const platformId = inject(PLATFORM_ID);
  if (!isPlatformBrowser(platformId)) return next(req);

  const authService = inject(AuthService);
  const router = inject(Router);

  const token = localStorage.getItem('token');
  if (!token) return next(req);

  const addBearer = (t: string) => req.clone({ setHeaders: { Authorization: `Bearer ${t}` } });

  const handle401 = (err: unknown) => {
    if (err instanceof HttpErrorResponse && err.status === 401) {
      authService.logoutDueToExpiry();
      router.navigate(['/sign-in']);
      return EMPTY;
    }
    return throwError(() => err);
  };

  if (req.url.includes('/auth/refresh')) {
    return next(addBearer(token)).pipe(catchError(handle401));
  }

  if (authService.isTokenExpiringSoon()) {
    return authService.refresh().pipe(
      switchMap(res => {
        localStorage.setItem('token', res.token);
        if (res.roleId != null) localStorage.setItem('roleId', String(res.roleId));
        return next(addBearer(res.token)).pipe(catchError(handle401));
      }),
      catchError(() => {
        authService.logoutDueToExpiry();
        router.navigate(['/sign-in']);
        return EMPTY;
      })
    );
  }

  return next(addBearer(token)).pipe(catchError(handle401));
};
