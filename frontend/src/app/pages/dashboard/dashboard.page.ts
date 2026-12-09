import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  shirtOutline,
  sparklesOutline,
  colorPaletteOutline,
  calendarOutline,
  cameraOutline,
  addOutline,
  arrowForwardOutline
} from 'ionicons/icons';
import { DashboardService } from '../../services/dashboard.service';
import { DashboardSummary, resolveMediaUrl } from '../../models/dressup.models';
import { ToastService } from '../../shared/toast/toast.service';

@Component({
  selector: 'app-dashboard-page',
  standalone: true,
  imports: [CommonModule, RouterLink, IonicModule],
  template: `
    <div class="dashboard-page">
      <div class="loading-box" *ngIf="loading">
        <ion-spinner name="crescent" color="primary"></ion-spinner>
        <p>Curating your atelier...</p>
      </div>

      <div class="notice-banner error" *ngIf="errorMessage">
        <span>{{ errorMessage }}</span>
      </div>

      <ng-container *ngIf="!loading && summary">
        <!-- Editorial Hero Welcome -->
        <section class="hero-banner dressup-card">
          <div class="hero-copy">
            <span class="kicker">PERSONAL DIGITAL WARDROBE</span>
            <h1>Bonjour, {{ summary.userName }}</h1>
            <p>
              Organize your favourite pieces, compose flat-lay looks in the studio,
              and get tailored styling picks for every day on your calendar.
            </p>
            <div class="quick-actions">
              <a routerLink="/wardrobe" [queryParams]="{ upload: '1' }" class="pill-btn pill-btn-primary">
                <ion-icon name="add-outline"></ion-icon>
                Upload Clothing
              </a>
              <a routerLink="/studio" class="pill-btn pill-btn-soft">
                <ion-icon name="color-palette-outline"></ion-icon>
                Open Outfit Studio
              </a>
              <a routerLink="/stylist" class="pill-btn pill-btn-outline">
                <ion-icon name="sparkles-outline"></ion-icon>
                Ask AI Stylist
              </a>
              <a routerLink="/try-on" class="pill-btn pill-btn-outline">
                <ion-icon name="camera-outline"></ion-icon>
                Virtual Try-On
              </a>
            </div>
          </div>

          <div class="hero-stats">
            <div class="stat-tile pink">
              <div class="stat-num">{{ summary.totalWardrobeItems }}</div>
              <div class="stat-label">Wardrobe Items</div>
            </div>
            <div class="stat-tile lavender">
              <div class="stat-num">{{ summary.totalSavedOutfits }}</div>
              <div class="stat-label">Saved Outfits</div>
            </div>
            <div class="stat-tile yellow">
              <div class="stat-num">{{ summary.plannedThisWeek }}</div>
              <div class="stat-label">Planned This Week</div>
            </div>
          </div>
        </section>

        <!-- Today's Outfit & AI Stylist Preview -->
        <section class="two-col-grid">
          <div class="dressup-card section-card">
            <div class="section-head">
              <div>
                <span class="mini-label">ON THE CALENDAR</span>
                <h2>Today's Outfit</h2>
              </div>
              <a routerLink="/calendar" class="text-link">
                Open Calendar <ion-icon name="arrow-forward-outline"></ion-icon>
              </a>
            </div>

            <div class="today-look" *ngIf="summary.todaysOutfit; else noTodayLook">
              <div class="today-collage checker-bg">
                <img
                  *ngFor="let piece of summary.todaysOutfit.outfit.items | slice:0:4"
                  [src]="mediaUrl(piece.imageUrl)"
                  [alt]="piece.clothingName"
                />
              </div>
              <div class="today-details">
                <span class="tag-chip pink">{{ summary.todaysOutfit.occasion || summary.todaysOutfit.outfit.occasion || 'Scheduled' }}</span>
                <h3>{{ summary.todaysOutfit.outfit.name }}</h3>
                <p *ngIf="summary.todaysOutfit.eventTitle">{{ summary.todaysOutfit.eventTitle }}</p>
                <p class="muted">{{ summary.todaysOutfit.outfit.items.length }} pieces styled</p>
              </div>
            </div>

            <ng-template #noTodayLook>
              <div class="empty-inline">
                <ion-icon name="calendar-outline"></ion-icon>
                <div>
                  <strong>Nothing scheduled for today yet</strong>
                  <p>Assign one of your saved outfits to today in the Outfit Calendar.</p>
                  <a routerLink="/calendar" class="pill-btn pill-btn-soft">Schedule Today's Look</a>
                </div>
              </div>
            </ng-template>
          </div>

          <div class="dressup-card section-card stylist-card">
            <div class="section-head">
              <div>
                <span class="mini-label">
                  {{ summary.stylistPreview.aiConfigured ? 'GEMINI AI STYLIST' : 'STYLIST PREVIEW (DEMO)' }}
                </span>
                <h2>AI Stylist Suggestions</h2>
              </div>
              <a routerLink="/stylist" class="text-link">
                Customize <ion-icon name="arrow-forward-outline"></ion-icon>
              </a>
            </div>

            <div class="notice-banner info" *ngIf="!summary.stylistPreview.aiConfigured">
              <span>{{ summary.stylistPreview.providerMessage }}</span>
            </div>

            <div class="stylist-highlight" *ngIf="summary.stylistPreview.suggestions.length > 0">
              <div class="tag-chip lavender">{{ summary.stylistPreview.suggestions[0].occasion }}</div>
              <h3>{{ summary.stylistPreview.suggestions[0].title }}</h3>
              <p>{{ summary.stylistPreview.suggestions[0].reasoning }}</p>
              <div class="preview-thumbs" *ngIf="summary.stylistPreview.suggestions[0].matchedItems.length > 0">
                <img
                  *ngFor="let item of summary.stylistPreview.suggestions[0].matchedItems | slice:0:4"
                  [src]="mediaUrl(item.imageUrl)"
                  [alt]="item.name"
                  class="checker-bg"
                />
              </div>
            </div>
          </div>
        </section>

        <!-- Recently Added Clothes -->
        <section class="section-block">
          <div class="section-head">
            <div>
              <span class="mini-label">FRESH IN YOUR CLOSET</span>
              <h2>Recently Added Clothes</h2>
            </div>
            <a routerLink="/wardrobe" class="text-link">
              View All Wardrobe <ion-icon name="arrow-forward-outline"></ion-icon>
            </a>
          </div>

          <div class="clothes-grid" *ngIf="summary.recentlyAddedClothes.length > 0; else emptyWardrobe">
            <a
              *ngFor="let item of summary.recentlyAddedClothes"
              routerLink="/wardrobe"
              class="dressup-card item-tile"
            >
              <div class="item-img-wrap checker-bg">
                <img [src]="mediaUrl(item.imageUrl)" [alt]="item.name" />
                <span class="cutout-badge" *ngIf="item.backgroundRemoved">Cutout PNG</span>
              </div>
              <div class="item-meta">
                <span class="tag-chip peach">{{ item.categoryName }}</span>
                <h4>{{ item.name }}</h4>
                <span class="muted" *ngIf="item.primaryColour">{{ item.primaryColour }}</span>
              </div>
            </a>
          </div>

          <ng-template #emptyWardrobe>
            <div class="dressup-card empty-state">
              <ion-icon name="shirt-outline"></ion-icon>
              <h3>Your wardrobe is waiting</h3>
              <p>Upload photos of your tops, denim, dresses, and shoes to unlock AI styling and Outfit Studio.</p>
              <a routerLink="/wardrobe" [queryParams]="{ upload: '1' }" class="pill-btn pill-btn-primary">
                Upload First Piece
              </a>
            </div>
          </ng-template>
        </section>

        <!-- Recently Created Outfits -->
        <section class="section-block">
          <div class="section-head">
            <div>
              <span class="mini-label">LOOKBOOK ARCHIVE</span>
              <h2>Recently Created Outfits</h2>
            </div>
            <a routerLink="/studio" class="text-link">
              Create New Outfit <ion-icon name="arrow-forward-outline"></ion-icon>
            </a>
          </div>

          <div class="outfits-grid" *ngIf="summary.recentlyCreatedOutfits.length > 0; else emptyOutfits">
            <a
              *ngFor="let outfit of summary.recentlyCreatedOutfits"
              routerLink="/studio"
              [queryParams]="{ outfitId: outfit.id }"
              class="dressup-card outfit-tile"
            >
              <div class="outfit-collage" [style.background]="outfit.canvasBackground || '#FFFDF9'">
                <img
                  *ngFor="let piece of outfit.items | slice:0:4"
                  [src]="mediaUrl(piece.imageUrl)"
                  [alt]="piece.clothingName"
                />
              </div>
              <div class="item-meta">
                <span class="tag-chip pink">{{ outfit.occasion || 'Everyday' }}</span>
                <h4>{{ outfit.name }}</h4>
                <span class="muted">{{ outfit.items.length }} items</span>
              </div>
            </a>
          </div>

          <ng-template #emptyOutfits>
            <div class="dressup-card empty-state">
              <ion-icon name="color-palette-outline"></ion-icon>
              <h3>No saved outfits yet</h3>
              <p>Drag and drop garments from your wardrobe onto the canvas in Outfit Studio.</p>
              <a routerLink="/studio" class="pill-btn pill-btn-soft">Go to Outfit Studio</a>
            </div>
          </ng-template>
        </section>
      </ng-container>
    </div>
  `,
  styleUrls: ['./dashboard.page.scss']
})
export class DashboardPage implements OnInit {
  loading = true;
  errorMessage = '';
  summary: DashboardSummary | null = null;

  constructor(private dashboardService: DashboardService, private toast: ToastService) {
    addIcons({
      shirtOutline,
      sparklesOutline,
      colorPaletteOutline,
      calendarOutline,
      cameraOutline,
      addOutline,
      arrowForwardOutline
    });
  }

  ngOnInit(): void {
    this.dashboardService.getSummary().subscribe({
      next: (data) => {
        this.summary = data;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.errorMessage = this.toast.extractError(err, 'Unable to load dashboard summary.');
      }
    });
  }

  mediaUrl(url?: string | null): string {
    return resolveMediaUrl(url);
  }
}
