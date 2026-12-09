import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  chevronBackOutline,
  chevronForwardOutline,
  addOutline,
  trashOutline,
  createOutline,
  closeOutline,
  calendarOutline
} from 'ionicons/icons';
import { CalendarService } from '../../services/calendar.service';
import { OutfitService } from '../../services/outfit.service';
import { CalendarEntry, Outfit, resolveMediaUrl } from '../../models/dressup.models';
import { ToastService } from '../../shared/toast/toast.service';

interface CalendarDayCell {
  isoDate: string;
  dayNumber: number;
  inCurrentMonth: boolean;
  isToday: boolean;
  entries: CalendarEntry[];
}

@Component({
  selector: 'app-calendar-page',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, IonicModule],
  template: `
    <div class="calendar-page">
      <header class="page-header">
        <div>
          <span class="kicker">MONTHLY LOOK PLANNER</span>
          <h1>Outfit Calendar</h1>
          <p class="subtitle">Schedule outfits to specific dates and prepare looks for upcoming events.</p>
        </div>

        <div class="month-controls">
          <button type="button" class="pill-btn pill-btn-outline" (click)="shiftMonth(-1)">
            <ion-icon name="chevron-back-outline"></ion-icon>
          </button>
          <span class="month-title">{{ monthLabel }}</span>
          <button type="button" class="pill-btn pill-btn-outline" (click)="shiftMonth(1)">
            <ion-icon name="chevron-forward-outline"></ion-icon>
          </button>
          <button type="button" class="pill-btn pill-btn-primary" (click)="openScheduleModal(todayIso)">
            <ion-icon name="add-outline"></ion-icon>
            Plan Outfit
          </button>
        </div>
      </header>

      <div class="calendar-layout">
        <!-- Monthly Grid -->
        <section class="dressup-card calendar-grid-card">
          <div class="weekdays">
            <span *ngFor="let w of weekdays">{{ w }}</span>
          </div>

          <div class="days-grid">
            <div
              *ngFor="let cell of calendarCells"
              class="day-cell"
              [class.muted-cell]="!cell.inCurrentMonth"
              [class.today-cell]="cell.isToday"
              [class.selected-cell]="selectedIsoDate === cell.isoDate"
              (click)="selectDate(cell.isoDate)"
            >
              <div class="day-top">
                <span class="day-num">{{ cell.dayNumber }}</span>
                <button
                  type="button"
                  class="add-day-btn"
                  (click)="$event.stopPropagation(); openScheduleModal(cell.isoDate)"
                  title="Schedule outfit"
                >
                  +
                </button>
              </div>

              <div class="day-entries">
                <div class="mini-look" *ngFor="let entry of cell.entries | slice:0:2">
                  <img
                    *ngIf="entry.outfit.items[0]"
                    [src]="mediaUrl(entry.outfit.items[0].imageUrl)"
                    [alt]="entry.outfit.name"
                  />
                  <span>{{ entry.eventTitle || entry.outfit.name }}</span>
                </div>
                <span class="more-badge" *ngIf="cell.entries.length > 2">+{{ cell.entries.length - 2 }} more</span>
              </div>
            </div>
          </div>
        </section>

        <!-- Day Agenda Inspector -->
        <aside class="dressup-card agenda-card">
          <div class="agenda-head">
            <div>
              <span class="kicker">SELECTED DATE</span>
              <h3>{{ selectedIsoDate }}</h3>
            </div>
            <button type="button" class="pill-btn pill-btn-soft" (click)="openScheduleModal(selectedIsoDate)">
              <ion-icon name="add-outline"></ion-icon>
              Assign Look
            </button>
          </div>

          <div class="agenda-list" *ngIf="selectedDayEntries.length > 0; else emptyDay">
            <div class="agenda-item" *ngFor="let entry of selectedDayEntries">
              <div class="agenda-thumbs checker-bg">
                <img
                  *ngFor="let p of entry.outfit.items | slice:0:3"
                  [src]="mediaUrl(p.imageUrl)"
                  [alt]="p.clothingName"
                />
              </div>
              <div class="agenda-info">
                <span class="tag-chip pink">{{ entry.occasion || entry.outfit.occasion || 'Planned' }}</span>
                <h4>{{ entry.outfit.name }}</h4>
                <p *ngIf="entry.eventTitle"><strong>Event:</strong> {{ entry.eventTitle }}</p>
                <p *ngIf="entry.notes" class="muted">{{ entry.notes }}</p>
                <div class="agenda-actions">
                  <button type="button" class="icon-btn" (click)="openEditEntry(entry)">
                    <ion-icon name="create-outline"></ion-icon> Edit
                  </button>
                  <button type="button" class="icon-btn danger" (click)="deleteEntry(entry)">
                    <ion-icon name="trash-outline"></ion-icon> Remove
                  </button>
                </div>
              </div>
            </div>
          </div>

          <ng-template #emptyDay>
            <div class="empty-agenda">
              <ion-icon name="calendar-outline"></ion-icon>
              <p>No outfits planned for {{ selectedIsoDate }}.</p>
              <button type="button" class="pill-btn pill-btn-outline" (click)="openScheduleModal(selectedIsoDate)">
                Schedule an Outfit
              </button>
            </div>
          </ng-template>
        </aside>
      </div>

      <!-- Schedule / Edit Modal -->
      <div class="modal-backdrop" *ngIf="showModal" (click)="closeModal()">
        <div class="modal-panel dressup-card" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <div>
              <span class="kicker">{{ editingEntryId ? 'UPDATE SCHEDULE' : 'PLAN OUTFIT' }}</span>
              <h2>{{ editingEntryId ? 'Edit Planned Outfit' : 'Schedule Outfit' }}</h2>
            </div>
            <button type="button" class="close-btn" (click)="closeModal()">
              <ion-icon name="close-outline"></ion-icon>
            </button>
          </div>

          <div class="notice-banner warning" *ngIf="outfits.length === 0">
            <span>You have no saved outfits yet. <a routerLink="/studio">Create an outfit in Outfit Studio</a> first.</span>
          </div>

          <div class="modal-form" *ngIf="outfits.length > 0">
            <div>
              <label class="field-label">Date *</label>
              <input type="date" class="dressup-input" [(ngModel)]="formState.plannedDate" />
            </div>

            <div>
              <label class="field-label">Select Outfit *</label>
              <select class="dressup-select" [(ngModel)]="formState.outfitId">
                <option *ngFor="let o of outfits" [ngValue]="o.id">{{ o.name }} ({{ o.items.length }} pcs)</option>
              </select>
            </div>

            <div>
              <label class="field-label">Event Title</label>
              <input type="text" class="dressup-input" [(ngModel)]="formState.eventTitle" placeholder="e.g. Client Presentation, Rooftop Dinner" />
            </div>

            <div>
              <label class="field-label">Occasion</label>
              <input type="text" class="dressup-input" [(ngModel)]="formState.occasion" placeholder="e.g. Work, Date Night" />
            </div>

            <div>
              <label class="field-label">Notes</label>
              <textarea rows="2" class="dressup-textarea" [(ngModel)]="formState.notes" placeholder="Bag, weather check, or shoe pairing"></textarea>
            </div>

            <div class="modal-footer">
              <button type="button" class="pill-btn pill-btn-outline" (click)="closeModal()">Cancel</button>
              <button type="button" class="pill-btn pill-btn-primary" (click)="saveSchedule()" [disabled]="saving">
                {{ saving ? 'Saving...' : 'Save to Calendar' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  `,
  styleUrls: ['./calendar.page.scss']
})
export class CalendarPage implements OnInit {
  readonly weekdays = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

  currentDate = new Date();
  todayIso = this.toIso(new Date());
  selectedIsoDate = this.todayIso;

  entries: CalendarEntry[] = [];
  outfits: Outfit[] = [];
  calendarCells: CalendarDayCell[] = [];

  showModal = false;
  editingEntryId: number | null = null;
  saving = false;
  formState = {
    plannedDate: this.todayIso,
    outfitId: 0,
    eventTitle: '',
    occasion: '',
    notes: ''
  };

  constructor(
    private calendarService: CalendarService,
    private outfitService: OutfitService,
    private toast: ToastService
  ) {
    addIcons({
      chevronBackOutline,
      chevronForwardOutline,
      addOutline,
      trashOutline,
      createOutline,
      closeOutline,
      calendarOutline
    });
  }

  ngOnInit(): void {
    this.outfitService.listOutfits().subscribe({
      next: (list) => {
        this.outfits = list;
        if (list.length > 0 && !this.formState.outfitId) {
          this.formState.outfitId = list[0].id;
        }
      }
    });
    this.loadMonth();
  }

  get monthLabel(): string {
    return this.currentDate.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
  }

  get selectedDayEntries(): CalendarEntry[] {
    return this.entries.filter((e) => e.plannedDate === this.selectedIsoDate);
  }

  shiftMonth(delta: number): void {
    this.currentDate = new Date(this.currentDate.getFullYear(), this.currentDate.getMonth() + delta, 1);
    this.loadMonth();
  }

  loadMonth(): void {
    const year = this.currentDate.getFullYear();
    const month = this.currentDate.getMonth() + 1;
    this.calendarService.listEntries(year, month).subscribe({
      next: (list) => {
        this.entries = list;
        this.buildGrid();
      },
      error: (err) => {
        this.toast.show(this.toast.extractError(err, 'Failed to load calendar.'), 'danger');
        this.buildGrid();
      }
    });
  }

  selectDate(iso: string): void {
    this.selectedIsoDate = iso;
  }

  openScheduleModal(isoDate: string): void {
    this.editingEntryId = null;
    this.formState = {
      plannedDate: isoDate,
      outfitId: this.outfits[0]?.id ?? 0,
      eventTitle: '',
      occasion: '',
      notes: ''
    };
    this.showModal = true;
  }

  openEditEntry(entry: CalendarEntry): void {
    this.editingEntryId = entry.id;
    this.formState = {
      plannedDate: entry.plannedDate,
      outfitId: entry.outfit.id,
      eventTitle: entry.eventTitle || '',
      occasion: entry.occasion || '',
      notes: entry.notes || ''
    };
    this.showModal = true;
  }

  closeModal(): void {
    this.showModal = false;
  }

  saveSchedule(): void {
    if (!this.formState.outfitId || !this.formState.plannedDate) return;
    this.saving = true;
    const payload = {
      outfitId: this.formState.outfitId,
      plannedDate: this.formState.plannedDate,
      eventTitle: this.formState.eventTitle,
      occasion: this.formState.occasion,
      notes: this.formState.notes
    };

    const req$ = this.editingEntryId
      ? this.calendarService.updateEntry(this.editingEntryId, payload)
      : this.calendarService.createEntry(payload);

    req$.subscribe({
      next: () => {
        this.saving = false;
        this.showModal = false;
        this.selectedIsoDate = this.formState.plannedDate;
        this.loadMonth();
        this.toast.show('Calendar updated!', 'success');
      },
      error: (err) => {
        this.saving = false;
        this.toast.show(this.toast.extractError(err, 'Could not save calendar entry.'), 'danger');
      }
    });
  }

  deleteEntry(entry: CalendarEntry): void {
    if (!confirm(`Remove "${entry.outfit.name}" from ${entry.plannedDate}?`)) return;
    this.calendarService.deleteEntry(entry.id).subscribe({
      next: () => {
        this.loadMonth();
        this.toast.show('Removed scheduled outfit.', 'success');
      },
      error: (err) => {
        this.toast.show(this.toast.extractError(err, 'Could not delete calendar entry.'), 'danger');
      }
    });
  }

  mediaUrl(url?: string | null): string {
    return resolveMediaUrl(url);
  }

  private buildGrid(): void {
    const year = this.currentDate.getFullYear();
    const month = this.currentDate.getMonth();
    const firstOfMonth = new Date(year, month, 1);
    const startOffset = (firstOfMonth.getDay() + 6) % 7; // Monday = 0
    const startDate = new Date(year, month, 1 - startOffset);

    const cells: CalendarDayCell[] = [];
    for (let i = 0; i < 42; i++) {
      const d = new Date(startDate.getFullYear(), startDate.getMonth(), startDate.getDate() + i);
      const iso = this.toIso(d);
      cells.push({
        isoDate: iso,
        dayNumber: d.getDate(),
        inCurrentMonth: d.getMonth() === month,
        isToday: iso === this.todayIso,
        entries: this.entries.filter((e) => e.plannedDate === iso)
      });
    }
    this.calendarCells = cells;
  }

  private toIso(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }
}
