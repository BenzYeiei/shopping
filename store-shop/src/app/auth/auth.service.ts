import { Injectable } from '@angular/core';
import { keycloak } from './keycloak';

@Injectable({ providedIn: 'root' })
export class AuthService {

  login() {
    keycloak.login();
  }

  register() {
    keycloak.register();
  }

  changePassword() {
    keycloak.login({ action: 'UPDATE_PASSWORD' });
  }

  logout() {
    const redirectUri = typeof window !== 'undefined' ? window.location.origin : '/';
    keycloak.logout({ redirectUri });
  }

  isAuthenticated(): boolean {
    return keycloak.authenticated ?? false;
  }

  isAdmin(): boolean {
    return keycloak.hasRealmRole('USER') || keycloak.hasRealmRole('ADMIN');
  }

  isSuperAdmin(): boolean {
    return keycloak.hasRealmRole('ADMIN');
  }

  getUsername(): string | undefined {
    return keycloak.tokenParsed?.['preferred_username'];
  }
}
