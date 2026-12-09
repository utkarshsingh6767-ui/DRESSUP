import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  sparklesOutline,
  gridOutline,
  shirtOutline,
  colorPaletteOutline,
  calendarOutline,
  cameraOutline,
  personCircleOutline,
  logOutOutline,
  homeOutline,
  addCircleOutline
} from 'ionicons/icons';
import { Subscription } from 'rxjs';
import { AuthService } from '../../services/auth.service';
import { UserSummary, resolveMediaUrl } from '../../models/dressup.models';

interface NavItem {
  label: string;
  shortLabel: string;
  route: string;
  icon: string;
}

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive, IonicModule],
  template: `
    <div class="shell-layout">
      <!-- Desktop Editorial Sidebar -->
      <aside class="sidebar">
        <div class="brand" routerLink="/dashboard">
          <span class="brand-mark">
            <ion-icon name="sparkles-outline"></ion-icon>
          </span>
          <div>
            <div class="brand-name">DRESSUP</div>
            <div class="brand-sub">Digital Atelier</div>
          </div>
        </div>

        <nav class="nav-list" aria-label="Primary Navigation">
          <a
            *ngFor="let item of navItems"
            [routerLink]="item.route"
            routerLinkActive="active"
            class="nav-item"
          >
            <ion-icon [name]="item.icon"></ion-icon>
            <span>{{ item.label }}</span>
          </a>
        </nav>

        <div class="sidebar-footer">
          <a routerLink="/wardrobe" [queryParams]="{ upload: '1' }" class="pill-btn pill-btn-primary upload-cta">
            <ion-icon name="add-circle-outline"></ion-icon>
            Add Wardrobe Piece
          </a>

          <div class="user-pill" *ngIf="user">
            <div class="avatar" routerLink="/profile">
              <img *ngIf="user.profilePhotoUrl" [src]="mediaUrl(user.profilePhotoUrl)" [alt]="user.name" />
              <span *ngIf="!user.profilePhotoUrl">{{ initials(user.name) }}</span>
            </div>
            <div class="user-meta" routerLink="/profile">
              <div class="user-name">{{ user.name }}</div>
              <div class="user-email">{{ user.email }}</div>
            </div>
            <button type="button" class="logout-icon-btn" (click)="logout()" title="Log out">
              <ion-icon name="log-out-outline"></ion-icon>
            </button>
          </div>
        </div>
      </aside>

      <!-- Main Viewport -->
      <div class="main-area">
        <!-- Mobile Top Bar -->
        <header class="mobile-header">
          <div class="brand-compact" routerLink="/dashboard">
            <span class="brand-mark small">
              <ion-icon name="sparkles-outline"></ion-icon>
            </span>
            <span class="brand-name">DRESSUP</span>
          </div>
          <div class="mobile-actions">
            <a routerLink="/profile" class="avatar small">
              <img *ngIf="user?.profilePhotoUrl" [src]="mediaUrl(user?.profilePhotoUrl)" [alt]="user?.name || 'Profile'" />
              <span *ngIf="!user?.profilePhotoUrl">{{ initials(user?.name || 'D') }}</span>
            </a>
            <button type="button" class="logout-icon-btn" (click)="logout()" title="Log out">
              <ion-icon name="log-out-outline"></ion-icon>
            </button>
          </div>
        </header>

        <main class="page-content">
          <router-outlet></router-outlet>
        </main>

        <!-- Mobile Bottom Nav -->
        <nav class="mobile-bottom-nav" aria-label="Mobile Navigation">
          <a
            *ngFor="let item of navItems"
            [routerLink]="item.route"
            routerLinkActive="active"
            class="mobile-nav-item"
          >
            <ion-icon [name]="item.icon"></ion-icon>
            <span>{{ item.shortLabel }}</span>
          </a>
        </nav>
      </div>
    </div>
  `,
  styleUrls: ['./app-shell.component.scss']
})
export class AppShellComponent implements OnInit, OnDestroy {
  user: UserSummary | null = null;
  private sub?: Subscription;

  readonly navItems: NavItem[] = [
    { label: 'Dashboard', shortLabel: 'Home', route: '/dashboard', icon: 'home-outline' },
    { label: 'My Wardrobe', shortLabel: 'Closet', route: '/wardrobe', icon: 'shirt-outline' },
    { label: 'Outfit Studio', shortLabel: 'Studio', route: '/studio', icon: 'color-palette-outline' },
    { label: 'AI Stylist', shortLabel: 'Stylist', route: '/stylist', icon: 'sparkles-outline' },
    { label: 'Outfit Calendar', shortLabel: 'Calendar', route: '/calendar', icon: 'calendar-outline' },
    { label: 'Virtual Try-On', shortLabel: 'Try-On', route: '/try-on', icon: 'camera-outline' },
    { label: 'Profile & Settings', shortLabel: 'Profile', route: '/profile', icon: 'person-circle-outline' }
  ];

  constructor(private authService: AuthService, private router: Router) {
    addIcons({
      sparklesOutline,
      gridOutline,
      shirtOutline,
      colorPaletteOutline,
      calendarOutline,
      cameraOutline,
      personCircleOutline,
      logOutOutline,
      homeOutline,
      addCircleOutline
    });
  }

  ngOnInit(): void {
    this.sub = this.authService.currentUser$.subscribe((u) => (this.user = u));
  }

  ngOnDestroy(): void {
    this.sub?.unsubscribe();
  }

  mediaUrl(url?: string | null): string {
    return resolveMediaUrl(url);
  }

  initials(name: string): string {
    return name
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((s) => s[0].toUpperCase())
      .join('');
  }

  logout(): void {
    this.authService.logout(true);
  }
}
