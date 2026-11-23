import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);

  login(username: string, password: string) {
    return this.http.post<{ token: string }>('/auth/login', { username, password });
  }

  register(username: string, email: string, password: string) {
    return this.http.post('/v1/users', { username, email, password, roleId: 1 });
  }
}
