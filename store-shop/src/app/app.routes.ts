import { Routes } from '@angular/router';
import { authGuard } from './auth/auth.guard';
import { guestGuard } from './auth/guest.guard';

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
