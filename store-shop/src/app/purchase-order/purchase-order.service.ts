import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { LookupStatus } from '../shared/lookup.model';
import { SupplierItem } from '../supplier/supplier.service';

export interface PoItemDetail {
  id: number;
  product: {
    id: number;
    code: string;
    name: string;
    price: number;
    stock: number;
    activeFlag: boolean | null;
  } | null;
  orderedQuantity: number;
  receivedQuantity: number;
  unitCost: number;
  subtotal: number;
  activeFlag: boolean | null;
}

export interface PurchaseOrder {
  id: number;
  code: string;
  status: LookupStatus | null;
  supplier: SupplierItem | null;
  totalAmount: number | null;
  totalQuantity: number | null;
  items: PoItemDetail[];
  activeFlag: boolean | null;
}

export interface CreatePoItemRequest {
  productId: number;
  orderedQuantity: number;
  unitCost: number;
}

export interface CreatePoRequest {
  supplierId: number;
  items: CreatePoItemRequest[];
}

export interface ReceivePoRequest {
  notes: string | null;
  items: { itemId: number; quantityReceived: number }[];
}

export interface ReceivePoHistoryItem {
  id: number;
  product: { id: number; code: string; name: string } | null;
  quantityReceived: number;
}

export interface ReceivePoHistory {
  id: number;
  code: string;
  receivedDate: string;
  receivedByUsername: string | null;
  notes: string | null;
  items: ReceivePoHistoryItem[];
}

@Injectable({ providedIn: 'root' })
export class PurchaseOrderService {
  private http = inject(HttpClient);

  getAll() { return this.http.get<PurchaseOrder[]>('/v1/purchase-orders'); }
  getOne(id: number) { return this.http.get<PurchaseOrder>(`/v1/purchase-orders/${id}`); }
  getReceives(id: number) { return this.http.get<ReceivePoHistory[]>(`/v1/purchase-orders/${id}/receives`); }
  create(req: CreatePoRequest) { return this.http.post<PurchaseOrder>('/v1/purchase-orders', req); }
  receive(id: number, req: ReceivePoRequest) { return this.http.post<PurchaseOrder>(`/v1/purchase-orders/${id}/receive`, req); }
  delete(id: number) { return this.http.delete<void>(`/v1/purchase-orders/${id}`); }
}
