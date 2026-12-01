import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface CategoryItem {
  id: number;
  name: string;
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

  create(request: ProductRequest) {
    return this.http.post('/v1/products', request);
  }

  getCategories() {
    return this.http.get<CategoryItem[]>('/v1/category');
  }
}
