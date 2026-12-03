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
    { id: 1, name: 'User' },
    { id: 3, name: 'Customer' },
  ];

  form = this.fb.group({
    username: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
    roleId: [3, Validators.required],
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
    const { username, email, password, roleId } = this.form.value;
    this.userService.create(username!, email!, password!, roleId!).subscribe({
      next: () => {
        this.success.set(true);
        this.loading.set(false);
        this.form.reset({ roleId: 3 });
      },
      error: () => {
        this.error.set('Failed to create user. Please try again.');
        this.loading.set(false);
      },
    });
  }
}
