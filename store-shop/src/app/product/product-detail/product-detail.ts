import { Component, inject, signal, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../auth/auth.service';
import { ProductService } from '../product.service';
import { ProductItem, CategoryItem } from '../product.model';

@Component({
  selector: 'app-product-detail',
  imports: [RouterLink, DecimalPipe, ReactiveFormsModule],
  templateUrl: './product-detail.html',
})
export class ProductDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private fb = inject(FormBuilder);
  private productService = inject(ProductService);
  authService = inject(AuthService);

  product = signal<ProductItem | null>(null);
  categories = signal<CategoryItem[]>([]);
  loading = signal(true);
  notFound = signal(false);
  editing = signal(false);
  saving = signal(false);
  toggling = signal(false);
  showConfirmModal = signal(false);
  error = signal('');

  form = this.fb.group({
    name: ['', Validators.required],
    description: [''],
    price: [null as number | null, [Validators.required, Validators.min(0)]],
    stock: [null as number | null, [Validators.required, Validators.min(0)]],
    categoryId: [null as number | null, Validators.required],
  });

  ngOnInit() {
    const code = this.route.snapshot.paramMap.get('code') ?? '';
    this.productService.getOne(code).subscribe({
      next: (data) => {
        this.product.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.notFound.set(true);
        this.loading.set(false);
      },
    });

    if (this.authService.isAdmin()) {
      this.productService.getCategories().subscribe((cats) => this.categories.set(cats));
    }
  }

  startEdit() {
    const p = this.product()!;
    this.form.setValue({
      name: p.name,
      description: p.description ?? '',
      price: p.price,
      stock: p.stock,
      categoryId: p.category?.id ?? null,
    });
    this.error.set('');
    this.editing.set(true);
  }

  cancelEdit() {
    this.editing.set(false);
  }

  openConfirmModal() {
    this.showConfirmModal.set(true);
  }

  cancelToggle() {
    this.showConfirmModal.set(false);
  }

  confirmToggle() {
    this.showConfirmModal.set(false);
    const p = this.product()!;
    const newActive = !p.activeFlag;
    this.toggling.set(true);
    this.productService.setActive(p.id, newActive).subscribe({
      next: () => {
        this.product.update((prev) => prev ? { ...prev, activeFlag: newActive } : prev);
        this.toggling.set(false);
      },
      error: () => {
        this.error.set('Failed to update status');
        this.toggling.set(false);
      },
    });
  }

  save() {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    this.saving.set(true);
    const v = this.form.value;
    this.productService.update(this.product()!.id, {
      name: v.name,
      description: v.description,
      price: v.price != null ? +v.price : null,
      stock: v.stock != null ? +v.stock : null,
      imageUrl: this.product()!.imageUrl,
      categoryId: v.categoryId != null ? +v.categoryId : null,
    }).subscribe({
      next: () => {
        this.productService.getOne(this.route.snapshot.paramMap.get('code') ?? '').subscribe((data) => {
          this.product.set(data);
          this.saving.set(false);
          this.editing.set(false);
        });
      },
      error: () => {
        this.error.set('Failed to save changes');
        this.saving.set(false);
      },
    });
  }
}
