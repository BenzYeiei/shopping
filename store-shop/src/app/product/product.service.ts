import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { CategoryItem, ProductItem, ProductRequest } from './product.model';

@Injectable({ providedIn: 'root' })
export class ProductService {
  private http = inject(HttpClient);

  getAll() {
    return this.http.get<ProductItem[]>('/v1/products');
  }

  getOne(code: string) {
    return this.http.get<ProductItem>(`/v1/products/${code}`);
  }

  update(id: number, request: ProductRequest) {
    return this.http.put(`/v1/products/${id}`, request);
  }

  create(request: ProductRequest) {
    return this.http.post('/v1/products', request);
  }

  getCategories() {
    return this.http.get<CategoryItem[]>('/v1/category');
  }

  setActive(id: number, active: boolean) {
    return this.http.patch(`/v1/products/${id}/active`, active);
  }
}
