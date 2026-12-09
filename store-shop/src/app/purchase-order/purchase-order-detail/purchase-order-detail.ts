import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DecimalPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import {
  PurchaseOrderService,
  PurchaseOrder,
  PoItemDetail,
  ReceivePoHistory,
} from '../purchase-order.service';

interface ReceiveRow {
  itemId: number;
  productName: string;
  orderedQuantity: number;
  receivedQuantity: number;
  remaining: number;
  quantityToReceive: number;
}

@Component({
  selector: 'app-purchase-order-detail',
  imports: [DecimalPipe, DatePipe, RouterLink, FormsModule],
  templateUrl: './purchase-order-detail.html',
})
export class PurchaseOrderDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private poService = inject(PurchaseOrderService);

  po = signal<PurchaseOrder | null>(null);
  receives = signal<ReceivePoHistory[]>([]);
  loading = signal(true);
  notFound = signal(false);

  showModal = signal(false);
  receiveRows: ReceiveRow[] = [];
  receiveNotes = '';
  receiveLoading = signal(false);
  receiveError = signal('');

  private poId = 0;

  ngOnInit() {
    this.poId = +(this.route.snapshot.paramMap.get('id') ?? 0);
    forkJoin({
      po: this.poService.getOne(this.poId),
      receives: this.poService.getReceives(this.poId),
    }).subscribe({
      next: ({ po, receives }) => {
        this.po.set(po);
        this.receives.set(receives);
        this.loading.set(false);
      },
      error: () => { this.notFound.set(true); this.loading.set(false); },
    });
  }

  get canReceive() {
    const code = this.po()?.status?.code;
    return code === 'PENDING' || code === 'PARTIAL';
  }

  remaining(item: PoItemDetail) {
    return item.orderedQuantity - item.receivedQuantity;
  }

  openReceiveModal() {
    this.receiveRows = (this.po()?.items ?? [])
      .filter(i => this.remaining(i) > 0)
      .map(i => ({
        itemId: i.id,
        productName: i.product?.name ?? '-',
        orderedQuantity: i.orderedQuantity,
        receivedQuantity: i.receivedQuantity,
        remaining: this.remaining(i),
        quantityToReceive: this.remaining(i),
      }));
    this.receiveNotes = '';
    this.receiveError.set('');
    this.showModal.set(true);
  }

  confirmReceive() {
    const items = this.receiveRows.filter(r => r.quantityToReceive > 0);
    if (items.length === 0) { this.receiveError.set('กรุณาระบุจำนวนที่รับ'); return; }
    if (items.some(r => r.quantityToReceive > r.remaining)) {
      this.receiveError.set('จำนวนที่รับเกิน remaining'); return;
    }

    this.receiveLoading.set(true);
    this.poService.receive(this.poId, {
      notes: this.receiveNotes || null,
      items: items.map(r => ({ itemId: r.itemId, quantityReceived: r.quantityToReceive })),
    }).subscribe({
      next: (updated) => {
        this.po.set(updated);
        this.showModal.set(false);
        this.receiveLoading.set(false);
        this.reloadReceives();
      },
      error: () => { this.receiveError.set('รับสินค้าไม่สำเร็จ'); this.receiveLoading.set(false); },
    });
  }

  private reloadReceives() {
    this.poService.getReceives(this.poId).subscribe({
      next: (data) => this.receives.set(data),
    });
  }
}
