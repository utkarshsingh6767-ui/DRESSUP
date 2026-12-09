import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { guestGuard } from './core/guest.guard';
import { AppShellComponent } from './shared/shell/app-shell.component';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/auth/auth.page').then((m) => m.AuthPage)
  },
  {
    path: 'signup',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/auth/auth.page').then((m) => m.AuthPage)
  },
  {
    path: '',
    component: AppShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        loadComponent: () => import('./pages/dashboard/dashboard.page').then((m) => m.DashboardPage)
      },
      {
        path: 'wardrobe',
        loadComponent: () => import('./pages/wardrobe/wardrobe.page').then((m) => m.WardrobePage)
      },
      {
        path: 'studio',
        loadComponent: () => import('./pages/outfit-studio/outfit-studio.page').then((m) => m.OutfitStudioPage)
      },
      {
        path: 'stylist',
        loadComponent: () => import('./pages/ai-stylist/ai-stylist.page').then((m) => m.AiStylistPage)
      },
      {
        path: 'calendar',
        loadComponent: () => import('./pages/calendar/calendar.page').then((m) => m.CalendarPage)
      },
      {
        path: 'try-on',
        loadComponent: () => import('./pages/try-on/try-on.page').then((m) => m.TryOnPage)
      },
      {
        path: 'profile',
        loadComponent: () => import('./pages/profile/profile.page').then((m) => m.ProfilePage)
      }
    ]
  },
  { path: '**', redirectTo: 'dashboard' }
];
