import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { UserService } from '../user.service';

@Component({
  selector: 'app-create-user',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './create-user.html',
})
export class CreateUserComponent {
  private fb = inject(FormBuilder);
  private userService = inject(UserService);

  roles = [
    { name: 'USER', label: 'User' },
    { name: 'CUSTOMER', label: 'Customer' },
  ];

  form = this.fb.group({
    username: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    temporaryPassword: ['', [Validators.required, Validators.minLength(6)]],
    roleName: ['CUSTOMER', Validators.required],
  });

  error = signal('');
  success = signal(false);
  loading = signal(false);

  get f() {
    return this.form.controls;
  }

  submit() {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    this.loading.set(true);
    this.error.set('');
    this.success.set(false);
    const { username, email, temporaryPassword, roleName } = this.form.value;
    this.userService.create(username!, email!, temporaryPassword!, roleName!).subscribe({
      next: () => {
        this.success.set(true);
        this.loading.set(false);
        this.form.reset({ roleName: 'CUSTOMER' });
      },
      error: () => {
        this.error.set('Failed to create user. Please try again.');
        this.loading.set(false);
      },
    });
  }
}
