import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface CategoryItem {
  id: number;
  name: string;
}

export interface ProductItem {
  id: number;
  code: string;
  name: string;
  description: string;
  price: number;
  stock: number;
  imageUrl: string | null;
  category: CategoryItem | null;
}

export interface ProductRequest {
  name?: string | null;
  description?: string | null;
  price?: number | null;
  stock?: number | null;
  imageUrl?: string | null;
  categoryId?: number | null;
}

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
}
