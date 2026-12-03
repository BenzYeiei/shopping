import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { AuthService } from './auth.service';

function makeToken(expOffsetMs: number): string {
  const exp = Math.floor((Date.now() + expOffsetMs) / 1000);
  const payload = btoa(JSON.stringify({ sub: 'user', exp }));
  return `header.${payload}.sig`;
}

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    localStorage.clear();
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  // --- login ---

  it('login ส่ง POST /auth/login พร้อม body', () => {
    service.login('admin', 'pass').subscribe();

    const req = http.expectOne('/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ username: 'admin', password: 'pass' });
    req.flush({ token: 'abc', roleId: 2 });
  });

  // --- register ---

  it('register ส่ง POST /auth/register พร้อม body', () => {
    service.register('user', 'user@test.com', 'pass').subscribe();

    const req = http.expectOne('/auth/register');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ username: 'user', email: 'user@test.com', password: 'pass' });
    req.flush({});
  });

  // --- refresh ---

  it('refresh ส่ง GET /auth/refresh', () => {
    service.refresh().subscribe();

    const req = http.expectOne('/auth/refresh');
    expect(req.request.method).toBe('GET');
    req.flush({ token: 'newtoken', roleId: 2 });
  });

  // --- logout ---

  it('logout ลบ token และ roleId ออกจาก localStorage', () => {
    localStorage.setItem('token', 'abc');
    localStorage.setItem('roleId', '2');

    service.logout();

    expect(localStorage.getItem('token')).toBeNull();
    expect(localStorage.getItem('roleId')).toBeNull();
  });

  // --- logoutDueToExpiry ---

  it('logoutDueToExpiry ตั้ง sessionExpired = true และล้าง localStorage', () => {
    localStorage.setItem('token', 'abc');
    service.sessionExpired.set(false);

    service.logoutDueToExpiry();

    expect(service.sessionExpired()).toBe(true);
    expect(localStorage.getItem('token')).toBeNull();
  });

  // --- getRoleId ---

  it('getRoleId คืน null เมื่อไม่มีใน localStorage', () => {
    expect(service.getRoleId()).toBeNull();
  });

  it('getRoleId คืนตัวเลขเมื่อมีค่าใน localStorage', () => {
    localStorage.setItem('roleId', '2');
    expect(service.getRoleId()).toBe(2);
  });

  it('getRoleId คืน null เมื่อค่าไม่ใช่ตัวเลข', () => {
    localStorage.setItem('roleId', 'abc');
    expect(service.getRoleId()).toBeNull();
  });

  // --- isAdmin ---

  it('isAdmin คืน true เมื่อ roleId = 1', () => {
    localStorage.setItem('roleId', '1');
    expect(service.isAdmin()).toBe(true);
  });

  it('isAdmin คืน true เมื่อ roleId = 2', () => {
    localStorage.setItem('roleId', '2');
    expect(service.isAdmin()).toBe(true);
  });

  it('isAdmin คืน false เมื่อ roleId = 3', () => {
    localStorage.setItem('roleId', '3');
    expect(service.isAdmin()).toBe(false);
  });

  it('isAdmin คืน false เมื่อไม่มี roleId', () => {
    expect(service.isAdmin()).toBe(false);
  });

  // --- isTokenExpiringSoon ---

  it('isTokenExpiringSoon คืน false เมื่อไม่มี token', () => {
    expect(service.isTokenExpiringSoon()).toBe(false);
  });

  it('isTokenExpiringSoon คืน false เมื่อ token ยังเหลือมากกว่า 10 นาที', () => {
    localStorage.setItem('token', makeToken(30 * 60 * 1000));
    expect(service.isTokenExpiringSoon()).toBe(false);
  });

  it('isTokenExpiringSoon คืน true เมื่อ token เหลือน้อยกว่า 10 นาที', () => {
    localStorage.setItem('token', makeToken(5 * 60 * 1000));
    expect(service.isTokenExpiringSoon()).toBe(true);
  });

  it('isTokenExpiringSoon คืน true เมื่อ token หมดอายุแล้ว', () => {
    localStorage.setItem('token', makeToken(-1000));
    expect(service.isTokenExpiringSoon()).toBe(true);
  });
});
