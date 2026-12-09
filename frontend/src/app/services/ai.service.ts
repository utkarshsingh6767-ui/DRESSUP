import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  AiAnalyzeClothingResponse,
  AiRecommendationRequest,
  AiRecommendationResponse
} from '../models/dressup.models';

@Injectable({ providedIn: 'root' })
export class AiService {
  private readonly baseUrl = `${environment.apiBaseUrl}/ai`;

  constructor(private http: HttpClient) {}

  getRecommendations(payload: AiRecommendationRequest): Observable<AiRecommendationResponse> {
    return this.http.post<AiRecommendationResponse>(`${this.baseUrl}/recommendations`, payload);
  }

  analyzeClothing(file: File): Observable<AiAnalyzeClothingResponse> {
    const fd = new FormData();
    fd.append('file', file);
    return this.http.post<AiAnalyzeClothingResponse>(`${this.baseUrl}/analyze-clothing`, fd);
  }
}
