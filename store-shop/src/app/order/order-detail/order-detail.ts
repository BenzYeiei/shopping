import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DecimalPipe } from '@angular/common';
import { OrderService, OrderItem } from '../order.service';

@Component({
  selector: 'app-order-detail',
  imports: [DecimalPipe, RouterLink],
  templateUrl: './order-detail.html',
})
export class OrderDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private orderService = inject(OrderService);

  order = signal<OrderItem | null>(null);
  loading = signal(true);
  notFound = signal(false);

  ngOnInit() {
    const code = this.route.snapshot.paramMap.get('code') ?? '';
    this.orderService.getOneByCode(code).subscribe({
      next: (data) => { this.order.set(data); this.loading.set(false); },
      error: () => { this.notFound.set(true); this.loading.set(false); },
    });
  }
}
