import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { CalendarEntry, CalendarEntryRequest } from '../models/dressup.models';

@Injectable({ providedIn: 'root' })
export class CalendarService {
  private readonly baseUrl = `${environment.apiBaseUrl}/calendar`;

  constructor(private http: HttpClient) {}

  listEntries(year?: number, month?: number): Observable<CalendarEntry[]> {
    let params = new HttpParams();
    if (year != null && month != null) {
      params = params.set('year', String(year)).set('month', String(month));
    }
    return this.http.get<CalendarEntry[]>(this.baseUrl, { params });
  }

  createEntry(payload: CalendarEntryRequest): Observable<CalendarEntry> {
    return this.http.post<CalendarEntry>(this.baseUrl, payload);
  }

  updateEntry(id: number, payload: CalendarEntryRequest): Observable<CalendarEntry> {
    return this.http.put<CalendarEntry>(`${this.baseUrl}/${id}`, payload);
  }

  deleteEntry(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
