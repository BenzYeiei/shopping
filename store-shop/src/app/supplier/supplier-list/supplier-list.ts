import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { SupplierService, SupplierItem } from '../supplier.service';

@Component({
  selector: 'app-supplier-list',
  templateUrl: './supplier-list.html',
})
export class SupplierListComponent implements OnInit {
  private supplierService = inject(SupplierService);
  private router = inject(Router);

  suppliers = signal<SupplierItem[]>([]);
  loading = signal(true);

  ngOnInit() {
    this.supplierService.getAll().subscribe({
      next: (data) => { this.suppliers.set(data); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  goCreate() { this.router.navigate(['/suppliers/create']); }
  goEdit(id: number) { this.router.navigate(['/suppliers', id, 'edit']); }
}
