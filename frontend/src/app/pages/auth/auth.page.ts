import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  eyeOutline,
  eyeOffOutline,
  sparklesOutline,
  logoGoogle,
  arrowForwardOutline
} from 'ionicons/icons';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../shared/toast/toast.service';
import { environment } from '../../../environments/environment';

declare global {
  interface Window {
    google?: {
      accounts: {
        id: {
          initialize: (cfg: { client_id: string; callback: (resp: { credential?: string }) => void }) => void;
          prompt: () => void;
        };
      };
    };
  }
}

@Component({
  selector: 'app-auth-page',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, IonicModule],
  template: `
    <div class="auth-split">
      <!-- Left Fashion Editorial Showcase -->
      <section class="editorial-panel">
        <div class="editorial-brand">
          <span class="brand-badge"><ion-icon name="sparkles-outline"></ion-icon></span>
          <span>DRESSUP</span>
        </div>

        <div class="editorial-hero">
          <span class="season-kicker">YOUR INTELLIGENT ATELIER</span>
          <h1>Curate your closet.<br />Style every moment.</h1>
          <p>
            Digitize your wardrobe with automatic cutouts, compose looks on a visual canvas,
            plan your calendar, and receive tailored styling from Gemini AI.
          </p>
        </div>

        <div class="moodboard-grid">
          <div class="mood-card blush">
            <div class="mood-label">WARDROBE STUDIO</div>
            <div class="mood-title">12 Categories &amp; Smart Colour Tags</div>
          </div>
          <div class="mood-card lavender">
            <div class="mood-label">AI STYLIST</div>
            <div class="mood-title">Weather &amp; Occasion Pairing</div>
          </div>
          <div class="mood-card yellow">
            <div class="mood-label">OUTFIT CANVAS</div>
            <div class="mood-title">Drag, Layer &amp; Schedule Looks</div>
          </div>
        </div>
      </section>

      <!-- Right Authentication Form -->
      <section class="form-panel">
        <div class="auth-card dressup-card">
          <div class="mode-switch">
            <button type="button" [class.active]="!isSignup" (click)="switchMode(false)">Sign In</button>
            <button type="button" [class.active]="isSignup" (click)="switchMode(true)">Create Account</button>
          </div>

          <h2>{{ isSignup ? 'Welcome to DRESSUP' : 'Welcome back' }}</h2>
          <p class="subtitle">
            {{ isSignup ? 'Start building your personal digital wardrobe.' : 'Sign in to access your closet and saved outfits.' }}
          </p>

          <div class="notice-banner error" *ngIf="errorMessage">
            <span>{{ errorMessage }}</span>
          </div>

          <div class="notice-banner warning" *ngIf="googleSetupNotice">
            <span>{{ googleSetupNotice }}</span>
          </div>

          <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
            <div class="field-group" *ngIf="isSignup">
              <label class="field-label" for="name">Full Name</label>
              <input
                id="name"
                type="text"
                class="dressup-input"
                formControlName="name"
                placeholder="e.g. Clara Laurent"
              />
              <div class="field-error" *ngIf="isInvalid('name')">
                Please enter your name (at least 2 characters).
              </div>
            </div>

            <div class="field-group">
              <label class="field-label" for="email">Email Address</label>
              <input
                id="email"
                type="email"
                class="dressup-input"
                formControlName="email"
                placeholder="you@example.com"
              />
              <div class="field-error" *ngIf="isInvalid('email')">
                Please enter a valid email address.
              </div>
            </div>

            <div class="field-group">
              <label class="field-label" for="password">Password</label>
              <div class="password-wrap">
                <input
                  id="password"
                  [type]="showPassword ? 'text' : 'password'"
                  class="dressup-input"
                  formControlName="password"
                  placeholder="At least 8 characters"
                />
                <button
                  type="button"
                  class="eye-btn"
                  (click)="showPassword = !showPassword"
                  [attr.aria-label]="showPassword ? 'Hide password' : 'Show password'"
                >
                  <ion-icon [name]="showPassword ? 'eye-off-outline' : 'eye-outline'"></ion-icon>
                </button>
              </div>
              <div class="field-error" *ngIf="isInvalid('password')">
                Password must be at least 8 characters long.
              </div>
            </div>

            <button type="submit" class="pill-btn pill-btn-primary submit-btn" [disabled]="loading">
              <span>{{ loading ? 'Please wait...' : (isSignup ? 'Create Wardrobe Account' : 'Sign In') }}</span>
              <ion-icon name="arrow-forward-outline" *ngIf="!loading"></ion-icon>
            </button>
          </form>

          <div class="divider"><span>or</span></div>

          <button type="button" class="pill-btn pill-btn-outline google-btn" (click)="handleGoogleSignIn()" [disabled]="loading">
            <ion-icon name="logo-google"></ion-icon>
            <span>Continue with Google</span>
          </button>
        </div>
      </section>
    </div>
  `,
  styleUrls: ['./auth.page.scss']
})
export class AuthPage implements OnInit {
  isSignup = false;
  showPassword = false;
  loading = false;
  errorMessage = '';
  googleSetupNotice = '';
  form: FormGroup;

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router,
    private route: ActivatedRoute,
    private toast: ToastService
  ) {
    addIcons({ eyeOutline, eyeOffOutline, sparklesOutline, logoGoogle, arrowForwardOutline });
    this.form = this.fb.group({
      name: [''],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(8)]]
    });
  }

  ngOnInit(): void {
    const path = this.route.snapshot.routeConfig?.path;
    this.switchMode(path === 'signup');
  }

  switchMode(signup: boolean): void {
    this.isSignup = signup;
    this.errorMessage = '';
    const nameCtrl = this.form.get('name');
    if (signup) {
      nameCtrl?.setValidators([Validators.required, Validators.minLength(2), Validators.maxLength(120)]);
    } else {
      nameCtrl?.clearValidators();
    }
    nameCtrl?.updateValueAndValidity();
  }

  isInvalid(field: string): boolean {
    const ctrl = this.form.get(field);
    return !!(ctrl && ctrl.invalid && (ctrl.dirty || ctrl.touched));
  }

  submit(): void {
    this.errorMessage = '';
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { name, email, password } = this.form.value;
    this.loading = true;

    const req$ = this.isSignup
      ? this.authService.signup(name, email, password)
      : this.authService.login(email, password);

    req$.subscribe({
      next: () => {
        this.loading = false;
        this.toast.show(this.isSignup ? 'Welcome to DRESSUP!' : 'Signed in successfully.', 'success');
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.loading = false;
        this.errorMessage = this.toast.extractError(err, 'Authentication failed. Please check your details.');
      }
    });
  }

  handleGoogleSignIn(): void {
    this.googleSetupNotice = '';
    this.errorMessage = '';
    const clientId = environment.googleClientId?.trim();
    if (!clientId) {
      this.googleSetupNotice =
        'Google Sign-In requires a Google Web Client ID in frontend environment.ts (googleClientId) and backend GOOGLE_CLIENT_ID in .env.';
      return;
    }

    if (!window.google?.accounts?.id) {
      this.loadGoogleScript(() => this.promptGoogle(clientId));
      return;
    }
    this.promptGoogle(clientId);
  }

  private promptGoogle(clientId: string): void {
    window.google?.accounts.id.initialize({
      client_id: clientId,
      callback: (response) => {
        if (!response.credential) {
          this.errorMessage = 'Google sign-in did not return an ID token.';
          return;
        }
        this.loading = true;
        this.authService.googleLogin(response.credential).subscribe({
          next: () => {
            this.loading = false;
            this.router.navigate(['/dashboard']);
          },
          error: (err) => {
            this.loading = false;
            this.errorMessage = this.toast.extractError(err, 'Google sign-in failed.');
          }
        });
      }
    });
    window.google?.accounts.id.prompt();
  }

  private loadGoogleScript(onload: () => void): void {
    const existing = document.getElementById('google-gsi-client');
    if (existing) {
      onload();
      return;
    }
    const script = document.createElement('script');
    script.id = 'google-gsi-client';
    script.src = 'https://accounts.google.com/gsi/client';
    script.async = true;
    script.defer = true;
    script.onload = onload;
    script.onerror = () => {
      this.errorMessage = 'Could not load Google Sign-In script. Check your network connection.';
    };
    document.head.appendChild(script);
  }
}
