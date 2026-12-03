import { inject, Injectable, PLATFORM_ID, signal } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private platformId = inject(PLATFORM_ID);

  sessionExpired = signal(false);

  login(username: string, password: string) {
    return this.http.post<{ token: string; roleId: number }>('/auth/login', { username, password });
  }

  register(username: string, email: string, password: string) {
    return this.http.post('/v1/users', { username, email, password, roleId: 1 });
  }

  refresh() {
    return this.http.get<{ token: string; roleId: number }>('/auth/refresh');
  }

  logout() {
    if (!isPlatformBrowser(this.platformId)) return;
    localStorage.removeItem('token');
    localStorage.removeItem('roleId');
  }

  logoutDueToExpiry() {
    this.sessionExpired.set(true);
    this.logout();
  }

  getRoleId(): number | null {
    if (!isPlatformBrowser(this.platformId)) return null;
    const roleId = localStorage.getItem('roleId');
    if (!roleId) return null;
    const parsed = parseInt(roleId);
    return isNaN(parsed) ? null : parsed;
  }

  isAdmin(): boolean {
    return this.getRoleId() === 2;
  }

  isTokenExpiringSoon(): boolean {
    if (!isPlatformBrowser(this.platformId)) return false;
    const token = localStorage.getItem('token');
    if (!token) return false;
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      return payload.exp * 1000 - Date.now() < 10 * 60 * 1000;
    } catch {
      return false;
    }
  }
}
