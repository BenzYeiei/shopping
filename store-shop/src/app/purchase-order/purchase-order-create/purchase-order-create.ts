import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { DecimalPipe } from '@angular/common';
import { PurchaseOrderService } from '../purchase-order.service';
import { SupplierService, SupplierItem } from '../../supplier/supplier.service';
import { ProductService } from '../../product/product.service';
import { ProductItem } from '../../product/product.model';

interface ItemRow {
  productId: number | null;
  orderedQuantity: number;
  unitCost: number;
}

@Component({
  selector: 'app-purchase-order-create',
  imports: [FormsModule, RouterLink, DecimalPipe],
  templateUrl: './purchase-order-create.html',
})
export class PurchaseOrderCreateComponent implements OnInit {
  private poService = inject(PurchaseOrderService);
  private supplierService = inject(SupplierService);
  private productService = inject(ProductService);
  private router = inject(Router);

  suppliers = signal<SupplierItem[]>([]);
  products = signal<ProductItem[]>([]);
  loading = signal(false);
  error = signal('');

  selectedSupplierId: number | null = null;
  items: ItemRow[] = [{ productId: null, orderedQuantity: 1, unitCost: 0 }];

  totalAmount = computed(() =>
    this.items.reduce((sum, item) => sum + (item.orderedQuantity * item.unitCost), 0)
  );

  ngOnInit() {
    this.supplierService.getAll().subscribe((data) => this.suppliers.set(data));
    this.productService.getAll().subscribe((data) => this.products.set(data));
  }

  addItem() {
    this.items = [...this.items, { productId: null, orderedQuantity: 1, unitCost: 0 }];
  }

  removeItem(index: number) {
    this.items = this.items.filter((_, i) => i !== index);
  }

  submit() {
    if (!this.selectedSupplierId) { this.error.set('กรุณาเลือก Supplier'); return; }
    if (this.items.some(i => !i.productId)) { this.error.set('กรุณาเลือกสินค้าทุกรายการ'); return; }
    if (this.items.some(i => i.orderedQuantity <= 0)) { this.error.set('จำนวนต้องมากกว่า 0'); return; }
    if (this.items.length === 0) { this.error.set('กรุณาเพิ่มสินค้าอย่างน้อย 1 รายการ'); return; }

    this.loading.set(true);
    this.poService.create({
      supplierId: this.selectedSupplierId,
      items: this.items.map(i => ({
        productId: i.productId!,
        orderedQuantity: i.orderedQuantity,
        unitCost: i.unitCost,
      })),
    }).subscribe({
      next: (po) => this.router.navigate(['/purchase-orders', po.id]),
      error: () => { this.error.set('สร้าง PO ไม่สำเร็จ'); this.loading.set(false); },
    });
  }
}
