import { Component, inject } from '@angular/core';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-sign-in',
  imports: [],
  templateUrl: './sign-in.html',
})
export class SignInComponent {
  protected authService = inject(AuthService);
}
