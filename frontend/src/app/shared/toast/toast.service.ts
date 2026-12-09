import { Injectable } from '@angular/core';
import { ToastController } from '@ionic/angular';

@Injectable({ providedIn: 'root' })
export class ToastService {
  constructor(private toastCtrl: ToastController) {}

  async show(message: string, color: 'success' | 'danger' | 'warning' | 'primary' = 'primary'): Promise<void> {
    const toast = await this.toastCtrl.create({
      message,
      duration: 3200,
      position: 'top',
      color,
      buttons: [{ text: 'Dismiss', role: 'cancel' }]
    });
    await toast.present();
  }

  extractError(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
    if (err && typeof err === 'object' && 'error' in err) {
      const httpErr = err as { error?: { message?: string }; message?: string };
      if (httpErr.error?.message) return httpErr.error.message;
      if (httpErr.message) return httpErr.message;
    }
    return fallback;
  }
}
