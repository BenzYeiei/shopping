import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { LookupStatus } from '../shared/lookup.model';

export interface OrderDetailItem {
  id: number;
  quantity: number;
  unitPrice: number;
  subtotal: number;
  product: {
    id: number;
    code: string;
    name: string;
    price: number;
    stock: number;
    imageUrl: string | null;
    category: { id: number; name: string } | null;
    activeFlag: boolean | null;
  } | null;
  activeFlag: boolean | null;
}

export interface OrderItem {
  id: number;
  code: string;
  totalAmount: number | null;
  totalQuantity: number | null;
  userId: number | null;
  username: string | null;
  items: OrderDetailItem[];
  status: LookupStatus | null;
  activeFlag: boolean | null;
}

export interface OrderCreatedResponse {
  id: number;
  code: string;
}

@Injectable({ providedIn: 'root' })
export class OrderService {
  private http = inject(HttpClient);

  getAll() {
    return this.http.get<OrderItem[]>('/v1/orders');
  }

  getOne(id: number) {
    return this.http.get<OrderItem>(`/v1/orders/${id}`);
  }

  getOneByCode(code: string) {
    return this.http.get<OrderItem>(`/v1/orders/code/${code}`);
  }

  create() {
    return this.http.post<OrderCreatedResponse>('/v1/orders', {});
  }

  createDetail(orderId: number, productId: number, quantity: number, unitPrice: number, subtotal: number) {
    return this.http.post<void>('/v1/order-details', { orderId, productId, quantity, unitPrice, subtotal });
  }
}
