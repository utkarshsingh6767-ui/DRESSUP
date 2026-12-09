import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.dressup.wardrobe',
  appName: 'DRESSUP',
  webDir: 'dist/dressup/browser',
  server: {
    androidScheme: 'http'
  }
};

export default config;
