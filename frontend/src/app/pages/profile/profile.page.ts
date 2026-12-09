import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import { cameraOutline, logOutOutline, saveOutline, checkmarkOutline } from 'ionicons/icons';
import { ProfileService } from '../../services/profile.service';
import { AuthService } from '../../services/auth.service';
import { Profile, resolveMediaUrl } from '../../models/dressup.models';
import { ToastService } from '../../shared/toast/toast.service';

@Component({
  selector: 'app-profile-page',
  standalone: true,
  imports: [CommonModule, FormsModule, IonicModule],
  template: `
    <div class="profile-page">
      <header class="page-header">
        <div>
          <span class="kicker">ACCOUNT &amp; STYLE IDENTITY</span>
          <h1>Profile &amp; Settings</h1>
          <p class="subtitle">Manage your personal details, aesthetic preferences, and wardrobe account.</p>
        </div>

        <button type="button" class="pill-btn pill-btn-outline" (click)="logout()">
          <ion-icon name="log-out-outline"></ion-icon>
          Log Out
        </button>
      </header>

      <div class="loading-box" *ngIf="loading">
        <ion-spinner name="crescent" color="primary"></ion-spinner>
      </div>

      <div class="profile-grid" *ngIf="!loading && profile">
        <!-- Left Identity Card -->
        <section class="dressup-card identity-card">
          <div class="avatar-ring" (click)="photoInput.click()">
            <img *ngIf="profile.profilePhotoUrl" [src]="mediaUrl(profile.profilePhotoUrl)" [alt]="profile.name" />
            <span *ngIf="!profile.profilePhotoUrl">{{ initials(profile.name) }}</span>
            <button type="button" class="cam-badge" title="Change photo">
              <ion-icon name="camera-outline"></ion-icon>
            </button>
            <input
              #photoInput
              type="file"
              accept="image/png,image/jpeg,image/webp"
              hidden
              (change)="onPhotoSelected($event)"
            />
          </div>

          <h2>{{ profile.name }}</h2>
          <p class="email">{{ profile.email }}</p>
          <span class="tag-chip lavender">{{ profile.authProvider }} Account</span>

          <div class="mini-stats">
            <div>
              <strong>{{ profile.totalClothingItems }}</strong>
              <span>Clothes</span>
            </div>
            <div>
              <strong>{{ profile.totalOutfits }}</strong>
              <span>Outfits</span>
            </div>
          </div>
        </section>

        <!-- Right Editable Preferences -->
        <section class="dressup-card settings-card">
          <h3>Personal &amp; Style Preferences</h3>

          <div class="form-row">
            <div>
              <label class="field-label">Full Name *</label>
              <input type="text" class="dressup-input" [(ngModel)]="form.name" />
            </div>

            <div>
              <label class="field-label">Email Address</label>
              <input type="email" class="dressup-input" [value]="profile.email" disabled />
            </div>
          </div>

          <div>
            <label class="field-label">Preferred Clothing Styles</label>
            <div class="chip-picker">
              <button
                type="button"
                class="choice-chip"
                *ngFor="let style of styleOptions"
                [class.selected]="selectedStyles.has(style)"
                (click)="toggleStyle(style)"
              >
                <ion-icon name="checkmark-outline" *ngIf="selectedStyles.has(style)"></ion-icon>
                {{ style }}
              </button>
            </div>
          </div>

          <div>
            <label class="field-label">Favourite Colours</label>
            <div class="chip-picker">
              <button
                type="button"
                class="choice-chip"
                *ngFor="let colour of colourOptions"
                [class.selected]="selectedColours.has(colour)"
                (click)="toggleColour(colour)"
              >
                <ion-icon name="checkmark-outline" *ngIf="selectedColours.has(colour)"></ion-icon>
                {{ colour }}
              </button>
            </div>
          </div>

          <div class="form-row">
            <div>
              <label class="field-label">Weather Temperature Unit</label>
              <select class="dressup-select" [(ngModel)]="form.defaultWeatherUnit">
                <option value="CELSIUS">Celsius (°C)</option>
                <option value="FAHRENHEIT">Fahrenheit (°F)</option>
              </select>
            </div>

            <div class="toggle-box">
              <label class="field-label">Calendar Reminders</label>
              <label class="switch-row">
                <input type="checkbox" [(ngModel)]="form.emailReminders" />
                <span>Enable outfit planning reminders</span>
              </label>
            </div>
          </div>

          <div class="save-row">
            <button type="button" class="pill-btn pill-btn-primary" (click)="save()" [disabled]="saving">
              <ion-icon name="save-outline"></ion-icon>
              {{ saving ? 'Saving...' : 'Save Profile & Settings' }}
            </button>
          </div>
        </section>
      </div>
    </div>
  `,
  styleUrls: ['./profile.page.scss']
})
export class ProfilePage implements OnInit {
  loading = true;
  saving = false;
  profile: Profile | null = null;

  readonly styleOptions = [
    'Modern Editorial',
    'Parisian Minimalist',
    'Romantic Pastel',
    'Street Chic',
    'Classic Tailored',
    'Bohemian Luxe',
    'Preppy'
  ];

  readonly colourOptions = [
    'Blush Pink',
    'Lavender',
    'Peach',
    'Cream & Ivory',
    'Butter Yellow',
    'Black',
    'Navy',
    'Sage Green'
  ];

  selectedStyles = new Set<string>();
  selectedColours = new Set<string>();

  form = {
    name: '',
    defaultWeatherUnit: 'CELSIUS',
    emailReminders: true
  };

  constructor(
    private profileService: ProfileService,
    private authService: AuthService,
    private toast: ToastService
  ) {
    addIcons({ cameraOutline, logOutOutline, saveOutline, checkmarkOutline });
  }

  ngOnInit(): void {
    this.profileService.getProfile().subscribe({
      next: (p) => {
        this.applyProfile(p);
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.show(this.toast.extractError(err, 'Unable to load profile.'), 'danger');
      }
    });
  }

  onPhotoSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;

    this.profileService.uploadPhoto(file).subscribe({
      next: (updated) => {
        this.applyProfile(updated);
        this.toast.show('Profile photo updated!', 'success');
      },
      error: (err) => {
        this.toast.show(this.toast.extractError(err, 'Failed to upload profile photo.'), 'danger');
      }
    });
  }

  toggleStyle(style: string): void {
    if (this.selectedStyles.has(style)) {
      this.selectedStyles.delete(style);
    } else {
      this.selectedStyles.add(style);
    }
  }

  toggleColour(colour: string): void {
    if (this.selectedColours.has(colour)) {
      this.selectedColours.delete(colour);
    } else {
      this.selectedColours.add(colour);
    }
  }

  save(): void {
    if (!this.form.name.trim()) {
      this.toast.show('Name cannot be empty.', 'warning');
      return;
    }

    this.saving = true;
    this.profileService
      .updateProfile({
        name: this.form.name.trim(),
        preferredStyles: Array.from(this.selectedStyles),
        favouriteColours: Array.from(this.selectedColours),
        defaultWeatherUnit: this.form.defaultWeatherUnit,
        emailReminders: this.form.emailReminders
      })
      .subscribe({
        next: (updated) => {
          this.saving = false;
          this.applyProfile(updated);
          this.toast.show('Profile & style preferences saved!', 'success');
        },
        error: (err) => {
          this.saving = false;
          this.toast.show(this.toast.extractError(err, 'Could not save profile.'), 'danger');
        }
      });
  }

  logout(): void {
    this.authService.logout(true);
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

  private applyProfile(p: Profile): void {
    this.profile = p;
    this.form = {
      name: p.name,
      defaultWeatherUnit: p.defaultWeatherUnit || 'CELSIUS',
      emailReminders: p.emailReminders
    };
    this.selectedStyles = new Set(p.preferredStyles || []);
    this.selectedColours = new Set(p.favouriteColours || []);
  }
}
