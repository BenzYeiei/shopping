export interface CategoryItem {
  id: number;
  name: string;
}

export interface ProductItem {
  id: number;
  code: string;
  name: string;
  description: string;
  price: number;
  stock: number;
  imageUrl: string | null;
  category: CategoryItem | null;
  activeFlag: boolean | null;
}

export interface ProductRequest {
  name?: string | null;
  description?: string | null;
  price?: number | null;
  stock?: number | null;
  imageUrl?: string | null;
  categoryId?: number | null;
}
