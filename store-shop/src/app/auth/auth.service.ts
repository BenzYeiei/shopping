import { inject, Injectable, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private platformId = inject(PLATFORM_ID);

  login(username: string, password: string) {
    return this.http.post<{ token: string; roleId: number }>('/auth/login', { username, password });
  }

  register(username: string, email: string, password: string) {
    return this.http.post('/v1/users', { username, email, password, roleId: 1 });
  }

  logout() {
    if (!isPlatformBrowser(this.platformId)) return;
    localStorage.removeItem('token');
    localStorage.removeItem('roleId');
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
}
