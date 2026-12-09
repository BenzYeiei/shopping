import { Routes } from '@angular/router';
import { authGuard } from './auth/auth.guard';
import { guestGuard } from './auth/guest.guard';
import { adminGuard } from './auth/admin.guard';
import { staffGuard } from './auth/staff.guard';

export const routes: Routes = [
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./home/home').then((m) => m.HomeComponent),
  },
  {
    path: 'products/:code',
    canActivate: [authGuard],
    loadComponent: () => import('./product/product-detail/product-detail').then((m) => m.ProductDetailComponent),
  },
  {
    path: 'orders',
    canActivate: [staffGuard],
    loadComponent: () => import('./order/order-list/order-list').then((m) => m.OrderListComponent),
  },
  {
    path: 'orders/:code',
    canActivate: [staffGuard],
    loadComponent: () => import('./order/order-detail/order-detail').then((m) => m.OrderDetailComponent),
  },
  {
    path: 'sale',
    canActivate: [staffGuard],
    loadComponent: () => import('./sale/sale').then((m) => m.SaleComponent),
  },
  {
    path: 'users/create',
    canActivate: [adminGuard],
    loadComponent: () => import('./user/create-user/create-user').then((m) => m.CreateUserComponent),
  },
  {
    path: 'suppliers',
    canActivate: [staffGuard],
    loadComponent: () => import('./supplier/supplier-list/supplier-list').then((m) => m.SupplierListComponent),
  },
  {
    path: 'suppliers/create',
    canActivate: [staffGuard],
    loadComponent: () => import('./supplier/supplier-form/supplier-form').then((m) => m.SupplierFormComponent),
  },
  {
    path: 'suppliers/:id/edit',
    canActivate: [staffGuard],
    loadComponent: () => import('./supplier/supplier-form/supplier-form').then((m) => m.SupplierFormComponent),
  },
  {
    path: 'purchase-orders',
    canActivate: [staffGuard],
    loadComponent: () => import('./purchase-order/purchase-order-list/purchase-order-list').then((m) => m.PurchaseOrderListComponent),
  },
  {
    path: 'purchase-orders/create',
    canActivate: [staffGuard],
    loadComponent: () => import('./purchase-order/purchase-order-create/purchase-order-create').then((m) => m.PurchaseOrderCreateComponent),
  },
  {
    path: 'purchase-orders/:id',
    canActivate: [staffGuard],
    loadComponent: () => import('./purchase-order/purchase-order-detail/purchase-order-detail').then((m) => m.PurchaseOrderDetailComponent),
  },
  {
    path: 'sign-in',
    canActivate: [guestGuard],
    loadComponent: () => import('./auth/sign-in/sign-in').then((m) => m.SignInComponent),
  },
  {
    path: 'sign-up',
    canActivate: [guestGuard],
    loadComponent: () => import('./auth/sign-up/sign-up').then((m) => m.SignUpComponent),
  },
];
