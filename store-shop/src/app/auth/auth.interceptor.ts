import { HttpInterceptorFn } from '@angular/common/http';
import { from, switchMap, catchError, EMPTY } from 'rxjs';
import { keycloak } from './keycloak';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!keycloak.authenticated) return next(req);

  return from(keycloak.updateToken(30)).pipe(
    catchError(() => {
      keycloak.login();
      return EMPTY;
    }),
    switchMap(() => next(req.clone({
      setHeaders: { Authorization: `Bearer ${keycloak.token}` },
    }))),
  );
};
