import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  cameraOutline,
  sparklesOutline,
  checkmarkCircleOutline,
  cloudUploadOutline,
  shirtOutline
} from 'ionicons/icons';
import { WardrobeService } from '../../services/wardrobe.service';
import { ProfileService } from '../../services/profile.service';
import { TryOnService } from '../../services/try-on.service';
import { ClothingItem, TryOnResponse, resolveMediaUrl } from '../../models/dressup.models';
import { ToastService } from '../../shared/toast/toast.service';

@Component({
  selector: 'app-try-on-page',
  standalone: true,
  imports: [CommonModule, RouterLink, IonicModule],
  template: `
    <div class="tryon-page">
      <header class="page-header">
        <div>
          <span class="kicker">VIRTUAL FITTING ROOM</span>
          <h1>Virtual Try-On</h1>
          <p class="subtitle">
            Upload your portrait, select garments from your wardrobe, and preview how they pair together.
          </p>
        </div>
      </header>

      <div class="tryon-grid">
        <!-- Step 1 & 2: Inputs -->
        <section class="dressup-card setup-card">
          <div class="step-block">
            <span class="step-num">1</span>
            <div>
              <h3>Your Portrait Photograph</h3>
              <p class="muted">Upload a clear front-facing photo or reuse your saved try-on portrait.</p>
            </div>
          </div>

          <div class="photo-drop checker-bg" (click)="photoInput.click()">
            <input
              #photoInput
              type="file"
              accept="image/png,image/jpeg,image/webp"
              hidden
              (change)="onPhotoSelected($event)"
            />
            <img *ngIf="localPreviewUrl || savedDefaultPhotoUrl" [src]="localPreviewUrl || mediaUrl(savedDefaultPhotoUrl)" alt="Your portrait" />
            <div class="drop-hint" *ngIf="!localPreviewUrl && !savedDefaultPhotoUrl">
              <ion-icon name="cloud-upload-outline"></ion-icon>
              <strong>Upload Your Photo</strong>
              <span>PNG, JPG, or WEBP (max 10 MB)</span>
            </div>
          </div>

          <div class="step-block">
            <span class="step-num">2</span>
            <div>
              <h3>Select Clothing Items ({{ selectedIds.size }} selected)</h3>
              <p class="muted">Pick up to 4 garments from your wardrobe.</p>
            </div>
          </div>

          <div class="wardrobe-picker" *ngIf="wardrobe.length > 0; else emptyWardrobe">
            <button
              type="button"
              class="pick-item checker-bg"
              *ngFor="let item of wardrobe"
              [class.selected]="selectedIds.has(item.id)"
              (click)="toggleItem(item.id)"
            >
              <img [src]="mediaUrl(item.imageUrl)" [alt]="item.name" />
              <span>{{ item.name }}</span>
              <ion-icon name="checkmark-circle-outline" class="check-mark" *ngIf="selectedIds.has(item.id)"></ion-icon>
            </button>
          </div>

          <ng-template #emptyWardrobe>
            <div class="notice-banner info">
              <span>Your wardrobe is empty. <a routerLink="/wardrobe">Upload garments first</a> to try them on.</span>
            </div>
          </ng-template>

          <button
            type="button"
            class="pill-btn pill-btn-primary generate-btn"
            (click)="generate()"
            [disabled]="generating || selectedIds.size === 0"
          >
            <ion-icon name="sparkles-outline"></ion-icon>
            {{ generating ? 'Generating Try-On...' : 'Generate Virtual Try-On' }}
          </button>
        </section>

        <!-- Step 3: Preview Result -->
        <section class="dressup-card result-card">
          <div class="result-head">
            <div>
              <span class="kicker">FITTING RESULT</span>
              <h2>Outfit Preview</h2>
            </div>
            <span class="tag-chip" [ngClass]="result.providerConfigured ? 'pink' : 'yellow'" *ngIf="result">
              {{ result.providerConfigured ? result.providerName : 'Sample Overlay Preview' }}
            </span>
          </div>

          <div class="notice-banner" [ngClass]="result.providerConfigured && result.generatedPreviewUrl ? 'success' : 'warning'" *ngIf="result">
            <span>{{ result.setupMessage }}</span>
          </div>

          <!-- Real Provider Output -->
          <div class="preview-stage checker-bg" *ngIf="result?.generatedPreviewUrl; else overlayOrIdle">
            <img [src]="mediaUrl(result!.generatedPreviewUrl)" alt="Generated virtual try-on" class="generated-img" />
          </div>

          <ng-template #overlayOrIdle>
            <div class="preview-stage checker-bg" *ngIf="result; else idleState">
              <div class="sample-composite">
                <img [src]="mediaUrl(result.personPhotoUrl)" alt="User portrait" class="portrait-base" />
                <div class="garment-overlay-rail">
                  <div class="overlay-chip" *ngFor="let g of result.selectedItems">
                    <img [src]="mediaUrl(g.imageUrl)" [alt]="g.name" />
                    <span>{{ g.name }}</span>
                  </div>
                </div>
              </div>
            </div>
          </ng-template>

          <ng-template #idleState>
            <div class="idle-stage">
              <ion-icon name="camera-outline"></ion-icon>
              <h3>Ready for fitting</h3>
              <p>Upload your photo and choose wardrobe garments on the left, then click Generate Virtual Try-On.</p>
            </div>
          </ng-template>
        </section>
      </div>
    </div>
  `,
  styleUrls: ['./try-on.page.scss']
})
export class TryOnPage implements OnInit {
  wardrobe: ClothingItem[] = [];
  selectedIds = new Set<number>();

  selectedPhoto: File | null = null;
  localPreviewUrl = '';
  savedDefaultPhotoUrl: string | null = null;

  generating = false;
  result: TryOnResponse | null = null;

  constructor(
    private wardrobeService: WardrobeService,
    private profileService: ProfileService,
    private tryOnService: TryOnService,
    private toast: ToastService
  ) {
    addIcons({ cameraOutline, sparklesOutline, checkmarkCircleOutline, cloudUploadOutline, shirtOutline });
  }

  ngOnInit(): void {
    this.wardrobeService.listItems().subscribe({
      next: (items) => (this.wardrobe = items)
    });
    this.profileService.getProfile().subscribe({
      next: (p) => {
        this.savedDefaultPhotoUrl = p.tryOnDefaultPhotoUrl || null;
      }
    });
  }

  onPhotoSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.selectedPhoto = file;
    const reader = new FileReader();
    reader.onload = () => {
      this.localPreviewUrl = String(reader.result || '');
    };
    reader.readAsDataURL(file);
  }

  toggleItem(id: number): void {
    if (this.selectedIds.has(id)) {
      this.selectedIds.delete(id);
    } else {
      if (this.selectedIds.size >= 4) {
        this.toast.show('Select up to 4 items for a clean try-on preview.', 'warning');
        return;
      }
      this.selectedIds.add(id);
    }
  }

  generate(): void {
    if (!this.selectedPhoto && !this.savedDefaultPhotoUrl) {
      this.toast.show('Please upload your photograph first.', 'warning');
      return;
    }
    if (this.selectedIds.size === 0) {
      this.toast.show('Select at least one clothing item from your wardrobe.', 'warning');
      return;
    }

    this.generating = true;
    this.tryOnService.generateTryOn(this.selectedPhoto, Array.from(this.selectedIds)).subscribe({
      next: (res) => {
        this.generating = false;
        this.result = res;
        this.savedDefaultPhotoUrl = res.personPhotoUrl;
      },
      error: (err) => {
        this.generating = false;
        this.toast.show(this.toast.extractError(err, 'Try-on request failed.'), 'danger');
      }
    });
  }

  mediaUrl(url?: string | null): string {
    return resolveMediaUrl(url);
  }
}
