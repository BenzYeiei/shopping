import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin, map, switchMap } from 'rxjs';
import { ProductService } from '../product/product.service';
import { ProductItem } from '../product/product.model';
import { OrderService } from '../order/order.service';

interface SaleItem {
  productId: number;
  code: string;
  name: string;
  imageUrl: string | null;
  unitPrice: number;
  quantity: number;
  maxStock: number;
}

@Component({
  selector: 'app-sale',
  imports: [DecimalPipe, FormsModule],
  templateUrl: './sale.html',
})
export class SaleComponent implements OnInit {
  private productService = inject(ProductService);
  private orderService = inject(OrderService);

  allProducts = signal<ProductItem[]>([]);
  search = signal('');
  items = signal<SaleItem[]>([]);
  loading = signal(false);
  error = signal('');
  successCode = signal('');

  searchResults = computed(() => {
    const q = this.search().toLowerCase().trim();
    if (!q) return [];
    return this.allProducts()
      .filter(p => p.stock > 0 && p.activeFlag === true)
      .filter(p => p.name.toLowerCase().includes(q) || p.code.toLowerCase().includes(q))
      .slice(0, 8);
  });

  totalQuantity = computed(() => this.items().reduce((sum, i) => sum + i.quantity, 0));
  totalAmount = computed(() => this.items().reduce((sum, i) => sum + i.quantity * i.unitPrice, 0));

  ngOnInit() {
    this.productService.getAll().subscribe(data => this.allProducts.set(data));
  }

  addProduct(product: ProductItem) {
    const existing = this.items().find(i => i.productId === product.id);
    if (existing) {
      if (existing.quantity < existing.maxStock) {
        this.items.update(list =>
          list.map(i => i.productId === product.id ? { ...i, quantity: i.quantity + 1 } : i)
        );
      }
    } else {
      this.items.update(list => [...list, {
        productId: product.id,
        code: product.code,
        name: product.name,
        imageUrl: product.imageUrl,
        unitPrice: product.price,
        quantity: 1,
        maxStock: product.stock,
      }]);
    }
    this.search.set('');
  }

  removeItem(productId: number) {
    this.items.update(list => list.filter(i => i.productId !== productId));
  }

  updateQty(productId: number, qty: number) {
    this.items.update(list =>
      list.map(i => i.productId === productId
        ? { ...i, quantity: Math.min(Math.max(1, qty), i.maxStock) }
        : i
      )
    );
  }

  submit() {
    if (this.items().length === 0 || this.loading()) return;
    this.loading.set(true);
    this.error.set('');
    this.successCode.set('');

    const items = this.items();
    this.orderService.create().pipe(
      switchMap(order =>
        forkJoin(
          items.map(item =>
            this.orderService.createDetail(
              order.id,
              item.productId,
              item.quantity,
              item.unitPrice,
              +(item.quantity * item.unitPrice).toFixed(2)
            )
          )
        ).pipe(map(() => order))
      )
    ).subscribe({
      next: (order) => {
        this.successCode.set(order.code);
        this.items.set([]);
        this.search.set('');
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(err?.error?.message || 'Failed to save sale');
        this.loading.set(false);
      },
    });
  }
}
