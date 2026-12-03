import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

function makeToken(expOffsetMs: number): string {
  const exp = Math.floor((Date.now() + expOffsetMs) / 1000);
  const payload = btoa(JSON.stringify({ sub: 'user', exp }));
  return `header.${payload}.sig`;
}

describe('authInterceptor', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let authService: AuthService;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
    authService = TestBed.inject(AuthService);
    router = TestBed.inject(Router);
    localStorage.clear();
  });

  afterEach(() => {
    controller.verify();
    localStorage.clear();
  });

  // --- header ---

  it('เพิ่ม Authorization header เมื่อมี token', () => {
    localStorage.setItem('token', 'my-token');

    http.get('/v1/products').subscribe();

    const req = controller.expectOne('/v1/products');
    expect(req.request.headers.get('Authorization')).toBe('Bearer my-token');
    req.flush([]);
  });

  it('ไม่เพิ่ม Authorization header เมื่อไม่มี token', () => {
    http.get('/v1/products').subscribe();

    const req = controller.expectOne('/v1/products');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush([]);
  });

  // --- refresh เมื่อ token ใกล้หมด ---

  it('เรียก /auth/refresh เมื่อ token ใกล้หมดอายุ แล้วใช้ token ใหม่', () => {
    localStorage.setItem('token', makeToken(5 * 60 * 1000));

    http.get('/v1/products').subscribe();

    const refreshReq = controller.expectOne('/auth/refresh');
    expect(refreshReq.request.method).toBe('GET');
    refreshReq.flush({ token: 'new-token', roleId: 2 });

    const productsReq = controller.expectOne('/v1/products');
    expect(productsReq.request.headers.get('Authorization')).toBe('Bearer new-token');
    productsReq.flush([]);

    expect(localStorage.getItem('token')).toBe('new-token');
  });

  // --- 401 handling ---

  it('เรียก logoutDueToExpiry และ navigate ไป /sign-in เมื่อได้ 401', () => {
    localStorage.setItem('token', makeToken(60 * 60 * 1000));
    const logoutSpy = vi.spyOn(authService, 'logoutDueToExpiry');
    const navSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    http.get('/v1/products').subscribe({ error: () => {} });

    const req = controller.expectOne('/v1/products');
    req.flush('Unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(logoutSpy).toHaveBeenCalled();
    expect(navSpy).toHaveBeenCalledWith(['/sign-in']);
  });

  // --- refresh fail ---

  it('logout เมื่อ refresh ล้มเหลว', () => {
    localStorage.setItem('token', makeToken(5 * 60 * 1000));
    const logoutSpy = vi.spyOn(authService, 'logoutDueToExpiry');
    vi.spyOn(router, 'navigate').mockResolvedValue(true);

    http.get('/v1/products').subscribe({ error: () => {} });

    const refreshReq = controller.expectOne('/auth/refresh');
    refreshReq.flush('Unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(logoutSpy).toHaveBeenCalled();
  });
});
