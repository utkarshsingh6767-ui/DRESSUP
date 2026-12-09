import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ClothingCategory, ClothingItem } from '../models/dressup.models';

export interface WardrobeFilters {
  search?: string;
  categoryId?: number | null;
  colour?: string;
  season?: string;
  occasion?: string;
}

export interface ClothingItemUpdatePayload {
  name?: string;
  categoryId?: number;
  brand?: string;
  primaryColour?: string;
  colours?: string[];
  seasons?: string[];
  occasions?: string[];
  tags?: string[];
  notes?: string;
}

@Injectable({ providedIn: 'root' })
export class WardrobeService {
  private readonly baseUrl = `${environment.apiBaseUrl}/wardrobe`;

  constructor(private http: HttpClient) {}

  getCategories(): Observable<ClothingCategory[]> {
    return this.http.get<ClothingCategory[]>(`${this.baseUrl}/categories`);
  }

  listItems(filters: WardrobeFilters = {}): Observable<ClothingItem[]> {
    let params = new HttpParams();
    if (filters.search) params = params.set('search', filters.search);
    if (filters.categoryId) params = params.set('categoryId', String(filters.categoryId));
    if (filters.colour) params = params.set('colour', filters.colour);
    if (filters.season) params = params.set('season', filters.season);
    if (filters.occasion) params = params.set('occasion', filters.occasion);
    return this.http.get<ClothingItem[]>(this.baseUrl, { params });
  }

  getItem(id: number): Observable<ClothingItem> {
    return this.http.get<ClothingItem>(`${this.baseUrl}/${id}`);
  }

  createItem(formData: FormData): Observable<ClothingItem> {
    return this.http.post<ClothingItem>(this.baseUrl, formData);
  }

  updateItem(id: number, payload: ClothingItemUpdatePayload): Observable<ClothingItem> {
    return this.http.put<ClothingItem>(`${this.baseUrl}/${id}`, payload);
  }

  replaceImage(id: number, file: File): Observable<ClothingItem> {
    const fd = new FormData();
    fd.append('file', file);
    return this.http.put<ClothingItem>(`${this.baseUrl}/${id}/image`, fd);
  }

  deleteItem(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
