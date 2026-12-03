import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { DecimalPipe } from '@angular/common';
import { OrderService, OrderItem } from '../order.service';

@Component({
  selector: 'app-order-list',
  imports: [DecimalPipe],
  templateUrl: './order-list.html',
})
export class OrderListComponent implements OnInit {
  private orderService = inject(OrderService);
  private router = inject(Router);

  orders = signal<OrderItem[]>([]);
  loading = signal(true);

  ngOnInit() {
    this.orderService.getAll().subscribe({
      next: (data) => { this.orders.set(data); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  goDetail(code: string) {
    this.router.navigate(['/orders', code]);
  }
}
