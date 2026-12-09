import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface SupplierItem {
  id: number;
  code: string;
  name: string;
  contact: string | null;
  address: string | null;
  taxId: string | null;
  paymentTerms: string | null;
  activeFlag: boolean | null;
}

export interface SupplierRequest {
  code: string;
  name: string;
  contact: string | null;
  address: string | null;
  taxId: string | null;
  paymentTerms: string | null;
}

@Injectable({ providedIn: 'root' })
export class SupplierService {
  private http = inject(HttpClient);

  getAll() { return this.http.get<SupplierItem[]>('/v1/suppliers'); }
  getOne(id: number) { return this.http.get<SupplierItem>(`/v1/suppliers/${id}`); }
  create(req: SupplierRequest) { return this.http.post<SupplierItem>('/v1/suppliers', req); }
  update(id: number, req: SupplierRequest) { return this.http.put<void>(`/v1/suppliers/${id}`, req); }
  delete(id: number) { return this.http.delete<void>(`/v1/suppliers/${id}`); }
}
