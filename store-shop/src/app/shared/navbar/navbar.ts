import { Component, inject, signal, OnInit } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../auth/auth.service';
import { ProductService, CategoryItem } from '../../product/product.service';

@Component({
  selector: 'app-navbar',
  imports: [RouterLink, ReactiveFormsModule],
  templateUrl: './navbar.html',
})
export class NavbarComponent implements OnInit {
  private router = inject(Router);
  private fb = inject(FormBuilder);
  authService = inject(AuthService);
  private productService = inject(ProductService);

  showModal = signal(false);
  loading = signal(false);
  error = signal('');
  categories = signal<CategoryItem[]>([]);
  imagePreview = signal<string | null>(null);

  form = this.fb.group({
    name: ['', Validators.required],
    description: [''],
    price: [null as number | null, [Validators.required, Validators.min(0)]],
    stock: [null as number | null, [Validators.required, Validators.min(0)]],
    imageUrl: [''],
    categoryId: [null as number | null, Validators.required],
  });

  ngOnInit() {
    if (this.authService.isAdmin()) {
      this.productService.getCategories().subscribe((cats) => this.categories.set(cats));
    }
  }

  openModal() {
    this.form.reset();
    this.error.set('');
    this.imagePreview.set(null);
    this.showModal.set(true);
  }

  onFileSelected(event: Event) {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const result = reader.result as string;
      this.imagePreview.set(result);
      this.form.controls.imageUrl.setValue(result);
    };
    reader.readAsDataURL(file);
  }

  closeModal() {
    this.showModal.set(false);
  }

  submit() {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;
    this.loading.set(true);
    const v = this.form.value;
    this.productService.create({
      name: v.name,
      description: v.description,
      price: v.price != null ? +v.price : null,
      stock: v.stock != null ? +v.stock : null,
      imageUrl: v.imageUrl,
      categoryId: v.categoryId != null ? +v.categoryId : null,
    }).subscribe({
      next: () => {
        this.loading.set(false);
        this.closeModal();
      },
      error: () => {
        this.error.set('Failed to create product');
        this.loading.set(false);
      },
    });
  }

  logout() {
    this.authService.logout();
    this.router.navigate(['/sign-in']);
  }
}
