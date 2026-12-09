import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Outfit, OutfitRequest } from '../models/dressup.models';

@Injectable({ providedIn: 'root' })
export class OutfitService {
  private readonly baseUrl = `${environment.apiBaseUrl}/outfits`;

  constructor(private http: HttpClient) {}

  listOutfits(): Observable<Outfit[]> {
    return this.http.get<Outfit[]>(this.baseUrl);
  }

  getOutfit(id: number): Observable<Outfit> {
    return this.http.get<Outfit>(`${this.baseUrl}/${id}`);
  }

  createOutfit(payload: OutfitRequest): Observable<Outfit> {
    return this.http.post<Outfit>(this.baseUrl, payload);
  }

  updateOutfit(id: number, payload: OutfitRequest): Observable<Outfit> {
    return this.http.put<Outfit>(`${this.baseUrl}/${id}`, payload);
  }

  deleteOutfit(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
