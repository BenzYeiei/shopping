import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { ProductService } from './product.service';

describe('ProductService', () => {
  let service: ProductService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ProductService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  // --- getAll ---

  it('getAll ส่ง GET /v1/products', () => {
    service.getAll().subscribe();

    const req = http.expectOne('/v1/products');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('getAll คืน list ที่ได้จาก server', () => {
    const mockData = [{ id: 1, code: 'ABC', name: 'Widget' }];
    let result: any;
    service.getAll().subscribe(r => (result = r));

    http.expectOne('/v1/products').flush(mockData);

    expect(result).toEqual(mockData);
  });

  // --- getOne ---

  it('getOne ส่ง GET /v1/products/:code', () => {
    service.getOne('TESTCODE1').subscribe();

    const req = http.expectOne('/v1/products/TESTCODE1');
    expect(req.request.method).toBe('GET');
    req.flush({});
  });

  // --- create ---

  it('create ส่ง POST /v1/products พร้อม body', () => {
    const payload = { name: 'New', categoryId: 1, price: 99 };
    service.create(payload).subscribe();

    const req = http.expectOne('/v1/products');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(payload);
    req.flush({});
  });

  // --- update ---

  it('update ส่ง PUT /v1/products/:id พร้อม body', () => {
    const payload = { name: 'Updated' };
    service.update(5, payload).subscribe();

    const req = http.expectOne('/v1/products/5');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(payload);
    req.flush({});
  });

  // --- setActive ---

  it('setActive ส่ง PATCH /v1/products/:id/active พร้อมค่า boolean', () => {
    service.setActive(7, false).subscribe();

    const req = http.expectOne('/v1/products/7/active');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toBe(false);
    req.flush(null);
  });

  it('setActive enable ส่ง PATCH พร้อม true', () => {
    service.setActive(7, true).subscribe();

    const req = http.expectOne('/v1/products/7/active');
    expect(req.request.body).toBe(true);
    req.flush(null);
  });

  // --- getCategories ---

  it('getCategories ส่ง GET /v1/category', () => {
    service.getCategories().subscribe();

    const req = http.expectOne('/v1/category');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });
});
