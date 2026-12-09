import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { DecimalPipe } from '@angular/common';
import { PurchaseOrderService, PurchaseOrder } from '../purchase-order.service';

@Component({
  selector: 'app-purchase-order-list',
  imports: [DecimalPipe],
  templateUrl: './purchase-order-list.html',
})
export class PurchaseOrderListComponent implements OnInit {
  private poService = inject(PurchaseOrderService);
  private router = inject(Router);

  orders = signal<PurchaseOrder[]>([]);
  loading = signal(true);

  ngOnInit() {
    this.poService.getAll().subscribe({
      next: (data) => { this.orders.set(data); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  goCreate() { this.router.navigate(['/purchase-orders/create']); }
  goDetail(id: number) { this.router.navigate(['/purchase-orders', id]); }
}
