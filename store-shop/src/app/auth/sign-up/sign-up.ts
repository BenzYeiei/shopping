import { Component, inject } from '@angular/core';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-sign-up',
  imports: [],
  templateUrl: './sign-up.html',
})
export class SignUpComponent {
  protected authService = inject(AuthService);
}
