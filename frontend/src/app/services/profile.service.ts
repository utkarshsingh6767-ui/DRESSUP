import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { Profile, ProfileUpdateRequest } from '../models/dressup.models';
import { AuthService } from './auth.service';

@Injectable({ providedIn: 'root' })
export class ProfileService {
  private readonly baseUrl = `${environment.apiBaseUrl}/profile`;

  constructor(private http: HttpClient, private authService: AuthService) {}

  getProfile(): Observable<Profile> {
    return this.http.get<Profile>(this.baseUrl);
  }

  updateProfile(payload: ProfileUpdateRequest): Observable<Profile> {
    return this.http.put<Profile>(this.baseUrl, payload).pipe(
      tap((p) => {
        const current = this.authService.getCurrentUserSnapshot();
        if (current) {
          this.authService.updateStoredUser({
            ...current,
            name: p.name,
            profilePhotoUrl: p.profilePhotoUrl,
            preferredStyles: p.preferredStyles,
            favouriteColours: p.favouriteColours
          });
        }
      })
    );
  }

  uploadPhoto(file: File): Observable<Profile> {
    const fd = new FormData();
    fd.append('file', file);
    return this.http.post<Profile>(`${this.baseUrl}/photo`, fd).pipe(
      tap((p) => {
        const current = this.authService.getCurrentUserSnapshot();
        if (current) {
          this.authService.updateStoredUser({
            ...current,
            profilePhotoUrl: p.profilePhotoUrl
          });
        }
      })
    );
  }
}
