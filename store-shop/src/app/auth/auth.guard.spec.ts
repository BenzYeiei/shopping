import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { provideRouter } from '@angular/router';
import { authGuard } from './auth.guard';
import { guestGuard } from './guest.guard';

describe('authGuard', () => {
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    router = TestBed.inject(Router);
    localStorage.clear();
  });

  afterEach(() => localStorage.clear());

  it('คืน true เมื่อมี token', () => {
    localStorage.setItem('token', 'abc');
    const result = TestBed.runInInjectionContext(() => authGuard());
    expect(result).toBe(true);
  });

  it('คืน false และ navigate ไป /sign-in เมื่อไม่มี token', () => {
    const spy = vi.spyOn(router, 'navigate');
    const result = TestBed.runInInjectionContext(() => authGuard());
    expect(result).toBe(false);
    expect(spy).toHaveBeenCalledWith(['/sign-in']);
  });
});

describe('guestGuard', () => {
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    router = TestBed.inject(Router);
    localStorage.clear();
  });

  afterEach(() => localStorage.clear());

  it('คืน true เมื่อไม่มี token', () => {
    const result = TestBed.runInInjectionContext(() => guestGuard());
    expect(result).toBe(true);
  });

  it('คืน false และ navigate ไป / เมื่อมี token', () => {
    localStorage.setItem('token', 'abc');
    const spy = vi.spyOn(router, 'navigate');
    const result = TestBed.runInInjectionContext(() => guestGuard());
    expect(result).toBe(false);
    expect(spy).toHaveBeenCalledWith(['/']);
  });
});
