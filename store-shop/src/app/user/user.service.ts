import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';

@Injectable({ providedIn: 'root' })
export class UserService {
  private http = inject(HttpClient);

  create(username: string, email: string, temporaryPassword: string, roleName: string) {
    return this.http.post('/v1/users', { username, email, temporaryPassword, roleName });
  }
}
