import { Component, computed, inject, signal, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProductService } from '../product/product.service';
import { CategoryItem, ProductItem } from '../product/product.model';

@Component({
  selector: 'app-home',
  imports: [RouterLink, DecimalPipe, FormsModule],
  templateUrl: './home.html',
})
export class HomeComponent implements OnInit {
  private productService = inject(ProductService);

  products = signal<ProductItem[]>([]);
  loading = signal(true);
  search = signal('');
  selectedCategory = signal<number | null>(null);

  categories = computed<CategoryItem[]>(() => {
    const seen = new Set<number>();
    return this.products()
      .filter(p => p.category && !seen.has(p.category.id) && seen.add(p.category.id))
      .map(p => p.category!);
  });

  filteredProducts = computed(() => {
    const q = this.search().toLowerCase().trim();
    const cat = this.selectedCategory();
    return this.products().filter(p => {
      const matchSearch = !q || p.name.toLowerCase().includes(q) || (p.description ?? '').toLowerCase().includes(q);
      const matchCat = cat === null || p.category?.id === cat;
      return matchSearch && matchCat;
    });
  });

  ngOnInit() {
    this.productService.getAll().subscribe({
      next: (data) => {
        this.products.set(data);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }
}
