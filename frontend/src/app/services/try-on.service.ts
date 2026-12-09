import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { TryOnResponse } from '../models/dressup.models';

@Injectable({ providedIn: 'root' })
export class TryOnService {
  private readonly baseUrl = `${environment.apiBaseUrl}/try-on`;

  constructor(private http: HttpClient) {}

  generateTryOn(personPhoto: File | null, clothingItemIds: number[]): Observable<TryOnResponse> {
    const fd = new FormData();
    if (personPhoto) {
      fd.append('personPhoto', personPhoto);
    }
    fd.append('clothingItemIds', clothingItemIds.join(','));
    return this.http.post<TryOnResponse>(this.baseUrl, fd);
  }
}
