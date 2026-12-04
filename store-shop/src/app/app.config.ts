import { ApplicationConfig, inject, PLATFORM_ID, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { HttpClient, provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import { isPlatformBrowser } from '@angular/common';
import { firstValueFrom } from 'rxjs';

import { routes } from './app.routes';
import { authInterceptor } from './auth/auth.interceptor';
import { keycloak } from './auth/keycloak';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withFetch(), withInterceptors([authInterceptor])),
    provideAppInitializer(async () => {
      const platformId = inject(PLATFORM_ID);
      const http = inject(HttpClient);
      if (!isPlatformBrowser(platformId)) return;
      try {
        await keycloak.init({ pkceMethod: 'S256' });
      } catch (e) {
        console.error('[Keycloak] init failed', e);
        return;
      }
      if (keycloak.authenticated) {
        await firstValueFrom(http.post('/auth/me', {})).catch((e) => console.error('[auth/me]', e));
      }
    }),
  ],
};
