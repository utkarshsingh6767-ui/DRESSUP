import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import { sparklesOutline, colorPaletteOutline, saveOutline, checkmarkCircleOutline } from 'ionicons/icons';
import { AiService } from '../../services/ai.service';
import { OutfitService } from '../../services/outfit.service';
import { AiOutfitSuggestion, AiRecommendationResponse, resolveMediaUrl } from '../../models/dressup.models';
import { ToastService } from '../../shared/toast/toast.service';

@Component({
  selector: 'app-ai-stylist-page',
  standalone: true,
  imports: [CommonModule, FormsModule, IonicModule],
  template: `
    <div class="stylist-page">
      <header class="page-header">
        <div>
          <span class="kicker">GEMINI PERSONAL STYLIST</span>
          <h1>AI Stylist</h1>
          <p class="subtitle">
            Tell DRESSUP your occasion, weather, mood, and formality to receive bespoke looks from your actual wardrobe.
          </p>
        </div>
      </header>

      <div class="stylist-layout">
        <!-- Left Styling Prompt Form -->
        <section class="dressup-card brief-card">
          <h3>Styling Brief</h3>

          <div>
            <label class="field-label">Occasion</label>
            <select class="dressup-select" [(ngModel)]="brief.occasion">
              <option value="Weekend Brunch">Weekend Brunch</option>
              <option value="Creative Office">Creative Office</option>
              <option value="Date Night">Date Night</option>
              <option value="Gallery Opening">Gallery Opening</option>
              <option value="Travel Day">Travel Day</option>
              <option value="Cocktail Party">Cocktail Party</option>
              <option value="Formal Dinner">Formal Dinner</option>
            </select>
          </div>

          <div>
            <label class="field-label">Weather</label>
            <input type="text" class="dressup-input" [(ngModel)]="brief.weather" placeholder="e.g. Sunny 23°C, Light Breeze" />
          </div>

          <div>
            <label class="field-label">Preferred Style</label>
            <select class="dressup-select" [(ngModel)]="brief.preferredStyle">
              <option value="Modern Editorial">Modern Editorial</option>
              <option value="Parisian Minimalist">Parisian Minimalist</option>
              <option value="Romantic Pastel">Romantic Pastel</option>
              <option value="Street Chic">Street Chic</option>
              <option value="Classic Tailored">Classic Tailored</option>
            </select>
          </div>

          <div>
            <label class="field-label">Colour Preference</label>
            <input type="text" class="dressup-input" [(ngModel)]="brief.colourPreference" placeholder="e.g. Blush Pink, Cream & Lavender" />
          </div>

          <div>
            <label class="field-label">Budget (for accessory extras)</label>
            <select class="dressup-select" [(ngModel)]="brief.budget">
              <option value="Use wardrobe only">Use wardrobe only</option>
              <option value="Under $50">Under $50</option>
              <option value="$50 - $150">$50 - $150</option>
              <option value="Flexible">Flexible</option>
            </select>
          </div>

          <div>
            <label class="field-label">Formality Level</label>
            <select class="dressup-select" [(ngModel)]="brief.formalityLevel">
              <option value="Relaxed Casual">Relaxed Casual</option>
              <option value="Smart Casual">Smart Casual</option>
              <option value="Business Chic">Business Chic</option>
              <option value="Evening Dressy">Evening Dressy</option>
            </select>
          </div>

          <button type="button" class="pill-btn pill-btn-primary submit-btn" (click)="generate()" [disabled]="loading">
            <ion-icon name="sparkles-outline"></ion-icon>
            {{ loading ? 'Styling your wardrobe...' : 'Generate Outfit Recommendations' }}
          </button>
        </section>

        <!-- Right Recommendations Feed -->
        <section class="results-col">
          <div class="loading-box dressup-card" *ngIf="loading">
            <ion-spinner name="crescent" color="primary"></ion-spinner>
            <p>Curating combinations from your wardrobe...</p>
          </div>

          <ng-container *ngIf="!loading && response">
            <div class="notice-banner" [ngClass]="response.aiConfigured ? 'success' : 'warning'">
              <ion-icon [name]="response.aiConfigured ? 'checkmark-circle-outline' : 'sparkles-outline'"></ion-icon>
              <div>
                <strong>{{ response.aiConfigured ? 'Gemini AI Active' : 'Demo Mode (Gemini API Key Not Configured)' }}</strong>
                <div>{{ response.providerMessage }}</div>
              </div>
            </div>

            <article class="dressup-card suggestion-card" *ngFor="let s of response.suggestions">
              <div class="suggestion-head">
                <div>
                  <span class="tag-chip pink">{{ s.occasion }}</span>
                  <h2>{{ s.title }}</h2>
                  <p class="summary">{{ s.styleSummary }}</p>
                </div>
                <div class="suggestion-actions" *ngIf="s.matchedItems.length > 0">
                  <button type="button" class="pill-btn pill-btn-soft" (click)="openInStudio(s)">
                    <ion-icon name="color-palette-outline"></ion-icon>
                    Open in Studio
                  </button>
                  <button type="button" class="pill-btn pill-btn-primary" (click)="saveLook(s)">
                    <ion-icon name="save-outline"></ion-icon>
                    Save Outfit
                  </button>
                </div>
              </div>

              <div class="matched-grid" *ngIf="s.matchedItems.length > 0">
                <div class="matched-piece checker-bg" *ngFor="let item of s.matchedItems">
                  <img [src]="mediaUrl(item.imageUrl)" [alt]="item.name" />
                  <div class="piece-caption">
                    <strong>{{ item.name }}</strong>
                    <span>{{ item.categoryName }}</span>
                  </div>
                </div>
              </div>

              <div class="reasoning-box">
                <strong>Why it works:</strong>
                <p>{{ s.reasoning }}</p>
              </div>

              <div class="extras-row">
                <div class="accessories-box">
                  <strong>Matching Accessories</strong>
                  <div class="chips-row">
                    <span class="tag-chip lavender" *ngFor="let acc of s.suggestedAccessories">{{ acc }}</span>
                  </div>
                </div>
                <div class="alt-box">
                  <strong>Alternative Combination</strong>
                  <p>{{ s.alternativeTip }}</p>
                </div>
              </div>
            </article>
          </ng-container>
        </section>
      </div>
    </div>
  `,
  styleUrls: ['./ai-stylist.page.scss']
})
export class AiStylistPage implements OnInit {
  brief = {
    occasion: 'Weekend Brunch',
    weather: 'Sunny 22°C',
    preferredStyle: 'Modern Editorial',
    colourPreference: 'Blush Pink & Cream',
    budget: 'Use wardrobe only',
    formalityLevel: 'Smart Casual'
  };

  loading = false;
  response: AiRecommendationResponse | null = null;

  constructor(
    private aiService: AiService,
    private outfitService: OutfitService,
    private router: Router,
    private toast: ToastService
  ) {
    addIcons({ sparklesOutline, colorPaletteOutline, saveOutline, checkmarkCircleOutline });
  }

  ngOnInit(): void {
    this.generate();
  }

  generate(): void {
    this.loading = true;
    this.aiService.getRecommendations(this.brief).subscribe({
      next: (res) => {
        this.response = res;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.show(this.toast.extractError(err, 'Unable to fetch stylist recommendations.'), 'danger');
      }
    });
  }

  openInStudio(s: AiOutfitSuggestion): void {
    this.router.navigate(['/studio'], {
      queryParams: { items: s.matchedItems.map((i) => i.id).join(',') }
    });
  }

  saveLook(s: AiOutfitSuggestion): void {
    if (s.matchedItems.length === 0) return;
    this.outfitService
      .createOutfit({
        name: s.title,
        occasion: s.occasion,
        season: 'All Season',
        notes: s.reasoning,
        canvasBackground: '#FFFDF9',
        aiGenerated: true,
        items: s.matchedItems.map((item, idx) => ({
          clothingItemId: item.id,
          positionX: 70 + (idx % 3) * 165,
          positionY: 60 + Math.floor(idx / 3) * 170,
          width: 170,
          height: 170,
          rotation: 0,
          zIndex: idx + 1
        }))
      })
      .subscribe({
        next: (saved) => {
          this.toast.show(`Saved "${saved.name}" to your outfits!`, 'success');
        },
        error: (err) => {
          this.toast.show(this.toast.extractError(err, 'Failed to save suggested outfit.'), 'danger');
        }
      });
  }

  mediaUrl(url?: string | null): string {
    return resolveMediaUrl(url);
  }
}
