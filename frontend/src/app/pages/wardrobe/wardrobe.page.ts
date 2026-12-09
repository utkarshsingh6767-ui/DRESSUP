import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  addOutline,
  searchOutline,
  sparklesOutline,
  trashOutline,
  createOutline,
  cloudUploadOutline,
  closeOutline,
  refreshOutline,
  shirtOutline
} from 'ionicons/icons';
import { WardrobeService } from '../../services/wardrobe.service';
import { AiService } from '../../services/ai.service';
import {
  AiAnalyzeClothingResponse,
  ClothingCategory,
  ClothingItem,
  resolveMediaUrl
} from '../../models/dressup.models';
import { ToastService } from '../../shared/toast/toast.service';

@Component({
  selector: 'app-wardrobe-page',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, IonicModule],
  template: `
    <div class="wardrobe-page">
      <header class="page-header">
        <div>
          <span class="kicker">DIGITAL CLOSET</span>
          <h1>My Wardrobe</h1>
          <p class="subtitle">Organize pieces, auto-tag with Gemini AI, and inspect transparent cutouts.</p>
        </div>
        <button type="button" class="pill-btn pill-btn-primary" (click)="openUploadModal()">
          <ion-icon name="add-outline"></ion-icon>
          Upload Clothing
        </button>
      </header>

      <!-- Search & Filter Bar -->
      <section class="filter-bar dressup-card">
        <div class="search-box">
          <ion-icon name="search-outline"></ion-icon>
          <input
            type="text"
            class="dressup-input"
            [(ngModel)]="filters.search"
            (ngModelChange)="loadItems()"
            placeholder="Search by item name, brand, colour, or tag..."
          />
        </div>

        <div class="filter-selects">
          <select class="dressup-select" [(ngModel)]="filters.colour" (ngModelChange)="loadItems()">
            <option value="">All Colours</option>
            <option *ngFor="let c of commonColours" [value]="c">{{ c }}</option>
          </select>

          <select class="dressup-select" [(ngModel)]="filters.season" (ngModelChange)="loadItems()">
            <option value="">All Seasons</option>
            <option *ngFor="let s of commonSeasons" [value]="s">{{ s }}</option>
          </select>

          <select class="dressup-select" [(ngModel)]="filters.occasion" (ngModelChange)="loadItems()">
            <option value="">All Occasions</option>
            <option *ngFor="let o of commonOccasions" [value]="o">{{ o }}</option>
          </select>

          <button type="button" class="pill-btn pill-btn-outline" (click)="resetFilters()">Reset</button>
        </div>

        <div class="category-pills">
          <button
            type="button"
            class="cat-pill"
            [class.active]="filters.categoryId === null"
            (click)="selectCategory(null)"
          >
            All ({{ items.length }})
          </button>
          <button
            type="button"
            class="cat-pill"
            *ngFor="let cat of categories"
            [class.active]="filters.categoryId === cat.id"
            (click)="selectCategory(cat.id)"
          >
            {{ cat.name }}
          </button>
        </div>
      </section>

      <div class="loading-box" *ngIf="loading">
        <ion-spinner name="crescent" color="primary"></ion-spinner>
        <p>Loading your wardrobe...</p>
      </div>

      <!-- Wardrobe Masonry Grid -->
      <section class="masonry-grid" *ngIf="!loading && items.length > 0">
        <article class="dressup-card garment-card" *ngFor="let item of items">
          <div class="garment-visual checker-bg" (click)="openEditModal(item)">
            <img [src]="mediaUrl(item.imageUrl)" [alt]="item.name" />
            <span class="status-pill removed" *ngIf="item.backgroundRemoved">Transparent PNG</span>
            <span class="status-pill original" *ngIf="!item.backgroundRemoved">Original Photo</span>
          </div>

          <div class="garment-body">
            <div class="garment-top">
              <span class="tag-chip pink">{{ item.categoryName }}</span>
              <span class="tag-chip yellow" *ngIf="item.aiDetected">AI Tagged</span>
            </div>

            <h3 (click)="openEditModal(item)">{{ item.name }}</h3>
            <p class="brand" *ngIf="item.brand">{{ item.brand }}</p>

            <div class="chips-row">
              <span class="tag-chip peach" *ngIf="item.primaryColour">{{ item.primaryColour }}</span>
              <span class="tag-chip lavender" *ngFor="let s of item.seasons | slice:0:2">{{ s }}</span>
            </div>

            <div class="card-actions">
              <button type="button" class="icon-action" (click)="openEditModal(item)" title="Edit item">
                <ion-icon name="create-outline"></ion-icon>
                Edit
              </button>
              <button type="button" class="icon-action danger" (click)="deleteItem(item)" title="Delete item">
                <ion-icon name="trash-outline"></ion-icon>
                Delete
              </button>
            </div>
          </div>
        </article>
      </section>

      <!-- Empty State -->
      <section class="dressup-card empty-state" *ngIf="!loading && items.length === 0">
        <ion-icon name="shirt-outline"></ion-icon>
        <h2>No clothing items found</h2>
        <p>Upload your first garment photo or clear active filters to browse your wardrobe.</p>
        <div class="empty-actions">
          <button type="button" class="pill-btn pill-btn-primary" (click)="openUploadModal()">
            <ion-icon name="cloud-upload-outline"></ion-icon>
            Upload Clothing
          </button>
          <button type="button" class="pill-btn pill-btn-outline" (click)="resetFilters()">Clear Filters</button>
        </div>
      </section>

      <!-- Upload Modal -->
      <div class="modal-backdrop" *ngIf="showUploadModal" (click)="closeUploadModal()">
        <div class="modal-panel dressup-card" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <div>
              <span class="kicker">NEW WARDROBE PIECE</span>
              <h2>Upload &amp; Digitize Garment</h2>
            </div>
            <button type="button" class="close-btn" (click)="closeUploadModal()">
              <ion-icon name="close-outline"></ion-icon>
            </button>
          </div>

          <form [formGroup]="uploadForm" (ngSubmit)="submitUpload()" class="modal-form">
            <div class="upload-dropzone checker-bg" (click)="fileInput.click()">
              <input
                #fileInput
                type="file"
                accept="image/png,image/jpeg,image/webp"
                hidden
                (change)="onFileSelected($event)"
              />
              <img *ngIf="previewDataUrl" [src]="previewDataUrl" alt="Selected garment preview" />
              <div class="drop-placeholder" *ngIf="!previewDataUrl">
                <ion-icon name="cloud-upload-outline"></ion-icon>
                <strong>Click to choose a PNG, JPG, or WEBP photo</strong>
                <span>Max 10 MB. Background removal runs automatically when configured.</span>
              </div>
            </div>

            <div class="ai-bar" *ngIf="selectedFile">
              <button
                type="button"
                class="pill-btn pill-btn-soft"
                (click)="runAiAnalyze()"
                [disabled]="analyzing"
              >
                <ion-icon name="sparkles-outline"></ion-icon>
                {{ analyzing ? 'Analyzing garment...' : 'Auto-Identify Category & Colours' }}
              </button>
              <span class="ai-note" *ngIf="aiAnalysis">{{ aiAnalysis.providerMessage }}</span>
            </div>

            <div class="form-grid">
              <div>
                <label class="field-label">Item Name *</label>
                <input type="text" class="dressup-input" formControlName="name" placeholder="e.g. Blush Silk Blouse" />
              </div>

              <div>
                <label class="field-label">Category *</label>
                <select class="dressup-select" formControlName="categoryId">
                  <option *ngFor="let cat of categories" [ngValue]="cat.id">{{ cat.name }}</option>
                </select>
              </div>

              <div>
                <label class="field-label">Primary Colour</label>
                <input type="text" class="dressup-input" formControlName="primaryColour" placeholder="e.g. Blush Pink" />
              </div>

              <div>
                <label class="field-label">Brand</label>
                <input type="text" class="dressup-input" formControlName="brand" placeholder="e.g. Zara, Mango" />
              </div>

              <div>
                <label class="field-label">Additional Colours (comma-separated)</label>
                <input type="text" class="dressup-input" formControlName="coloursCsv" placeholder="Ivory, Gold" />
              </div>

              <div>
                <label class="field-label">Seasons (comma-separated)</label>
                <input type="text" class="dressup-input" formControlName="seasonsCsv" placeholder="Spring, Summer" />
              </div>

              <div>
                <label class="field-label">Occasions (comma-separated)</label>
                <input type="text" class="dressup-input" formControlName="occasionsCsv" placeholder="Brunch, Work" />
              </div>

              <div>
                <label class="field-label">Tags (comma-separated)</label>
                <input type="text" class="dressup-input" formControlName="tagsCsv" placeholder="linen, tailored" />
              </div>
            </div>

            <div>
              <label class="field-label">Notes</label>
              <textarea rows="2" class="dressup-textarea" formControlName="notes" placeholder="Fit notes or styling ideas"></textarea>
            </div>

            <div class="modal-footer">
              <button type="button" class="pill-btn pill-btn-outline" (click)="closeUploadModal()">Cancel</button>
              <button type="submit" class="pill-btn pill-btn-primary" [disabled]="uploading || !selectedFile">
                {{ uploading ? 'Uploading & Processing...' : 'Save to Wardrobe' }}
              </button>
            </div>
          </form>
        </div>
      </div>

      <!-- Edit Modal -->
      <div class="modal-backdrop" *ngIf="editingItem" (click)="closeEditModal()">
        <div class="modal-panel dressup-card" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <div>
              <span class="kicker">EDIT GARMENT</span>
              <h2>{{ editingItem.name }}</h2>
            </div>
            <button type="button" class="close-btn" (click)="closeEditModal()">
              <ion-icon name="close-outline"></ion-icon>
            </button>
          </div>

          <div class="notice-banner" [ngClass]="editingItem.backgroundRemoved ? 'success' : 'warning'" *ngIf="editingItem.backgroundRemovalMessage">
            <span>{{ editingItem.backgroundRemovalMessage }}</span>
          </div>

          <div class="edit-image-row">
            <div class="edit-preview checker-bg">
              <img
                [src]="mediaUrl(showOriginalInEdit ? editingItem.originalImageUrl : editingItem.imageUrl)"
                [alt]="editingItem.name"
              />
            </div>
            <div class="edit-image-controls">
              <button
                type="button"
                class="pill-btn pill-btn-outline"
                *ngIf="editingItem.backgroundRemoved"
                (click)="showOriginalInEdit = !showOriginalInEdit"
              >
                <ion-icon name="refresh-outline"></ion-icon>
                {{ showOriginalInEdit ? 'View Transparent PNG' : 'Compare Original Image' }}
              </button>

              <input
                #replaceInput
                type="file"
                accept="image/png,image/jpeg,image/webp"
                hidden
                (change)="onReplaceImage($event)"
              />
              <button type="button" class="pill-btn pill-btn-soft" (click)="replaceInput.click()" [disabled]="savingEdit">
                <ion-icon name="cloud-upload-outline"></ion-icon>
                Replace Image
              </button>
            </div>
          </div>

          <form [formGroup]="editForm" (ngSubmit)="submitEdit()" class="modal-form">
            <div class="form-grid">
              <div>
                <label class="field-label">Item Name *</label>
                <input type="text" class="dressup-input" formControlName="name" />
              </div>

              <div>
                <label class="field-label">Category *</label>
                <select class="dressup-select" formControlName="categoryId">
                  <option *ngFor="let cat of categories" [ngValue]="cat.id">{{ cat.name }}</option>
                </select>
              </div>

              <div>
                <label class="field-label">Primary Colour</label>
                <input type="text" class="dressup-input" formControlName="primaryColour" />
              </div>

              <div>
                <label class="field-label">Brand</label>
                <input type="text" class="dressup-input" formControlName="brand" />
              </div>

              <div>
                <label class="field-label">Colours</label>
                <input type="text" class="dressup-input" formControlName="coloursCsv" />
              </div>

              <div>
                <label class="field-label">Seasons</label>
                <input type="text" class="dressup-input" formControlName="seasonsCsv" />
              </div>

              <div>
                <label class="field-label">Occasions</label>
                <input type="text" class="dressup-input" formControlName="occasionsCsv" />
              </div>

              <div>
                <label class="field-label">Tags</label>
                <input type="text" class="dressup-input" formControlName="tagsCsv" />
              </div>
            </div>

            <div>
              <label class="field-label">Notes</label>
              <textarea rows="2" class="dressup-textarea" formControlName="notes"></textarea>
            </div>

            <div class="modal-footer">
              <button type="button" class="pill-btn pill-btn-outline" (click)="closeEditModal()">Cancel</button>
              <button type="submit" class="pill-btn pill-btn-primary" [disabled]="savingEdit || editForm.invalid">
                {{ savingEdit ? 'Saving...' : 'Save Changes' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  `,
  styleUrls: ['./wardrobe.page.scss']
})
export class WardrobePage implements OnInit {
  categories: ClothingCategory[] = [];
  items: ClothingItem[] = [];
  loading = true;

  filters = {
    search: '',
    categoryId: null as number | null,
    colour: '',
    season: '',
    occasion: ''
  };

  readonly commonColours = ['Blush Pink', 'Ivory', 'Black', 'Lavender', 'Peach', 'Butter Yellow', 'Navy', 'Sage', 'Denim'];
  readonly commonSeasons = ['Spring', 'Summer', 'Autumn', 'Winter', 'All Season'];
  readonly commonOccasions = ['Casual', 'Work', 'Brunch', 'Date Night', 'Party', 'Formal', 'Travel'];

  showUploadModal = false;
  selectedFile: File | null = null;
  previewDataUrl = '';
  analyzing = false;
  uploading = false;
  aiAnalysis: AiAnalyzeClothingResponse | null = null;
  uploadForm: FormGroup;

  editingItem: ClothingItem | null = null;
  editForm: FormGroup;
  savingEdit = false;
  showOriginalInEdit = false;

  constructor(
    private fb: FormBuilder,
    private wardrobeService: WardrobeService,
    private aiService: AiService,
    private toast: ToastService,
    private route: ActivatedRoute
  ) {
    addIcons({
      addOutline,
      searchOutline,
      sparklesOutline,
      trashOutline,
      createOutline,
      cloudUploadOutline,
      closeOutline,
      refreshOutline,
      shirtOutline
    });

    this.uploadForm = this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(160)]],
      categoryId: [null, Validators.required],
      brand: [''],
      primaryColour: [''],
      coloursCsv: [''],
      seasonsCsv: ['Spring, Summer'],
      occasionsCsv: ['Casual'],
      tagsCsv: [''],
      notes: ['']
    });

    this.editForm = this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(160)]],
      categoryId: [null, Validators.required],
      brand: [''],
      primaryColour: [''],
      coloursCsv: [''],
      seasonsCsv: [''],
      occasionsCsv: [''],
      tagsCsv: [''],
      notes: ['']
    });
  }

  ngOnInit(): void {
    this.wardrobeService.getCategories().subscribe({
      next: (cats) => {
        this.categories = cats;
        if (cats.length > 0 && !this.uploadForm.value.categoryId) {
          this.uploadForm.patchValue({ categoryId: cats[0].id });
        }
      }
    });

    this.route.queryParams.subscribe((params) => {
      if (params['upload'] === '1') {
        this.openUploadModal();
      }
    });

    this.loadItems();
  }

  loadItems(): void {
    this.loading = true;
    this.wardrobeService.listItems(this.filters).subscribe({
      next: (list) => {
        this.items = list;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.toast.show(this.toast.extractError(err, 'Failed to load wardrobe.'), 'danger');
      }
    });
  }

  selectCategory(catId: number | null): void {
    this.filters.categoryId = catId;
    this.loadItems();
  }

  resetFilters(): void {
    this.filters = { search: '', categoryId: null, colour: '', season: '', occasion: '' };
    this.loadItems();
  }

  openUploadModal(): void {
    this.showUploadModal = true;
    this.selectedFile = null;
    this.previewDataUrl = '';
    this.aiAnalysis = null;
    this.uploadForm.reset({
      name: '',
      categoryId: this.categories[0]?.id ?? null,
      brand: '',
      primaryColour: '',
      coloursCsv: '',
      seasonsCsv: 'Spring, Summer',
      occasionsCsv: 'Casual',
      tagsCsv: '',
      notes: ''
    });
  }

  closeUploadModal(): void {
    this.showUploadModal = false;
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.selectedFile = file;
    this.aiAnalysis = null;

    const reader = new FileReader();
    reader.onload = () => {
      this.previewDataUrl = String(reader.result || '');
    };
    reader.readAsDataURL(file);
  }

  runAiAnalyze(): void {
    if (!this.selectedFile) return;
    this.analyzing = true;
    this.aiService.analyzeClothing(this.selectedFile).subscribe({
      next: (res) => {
        this.analyzing = false;
        this.aiAnalysis = res;
        this.uploadForm.patchValue({
          name: res.suggestedName || this.uploadForm.value.name,
          categoryId: res.suggestedCategoryId ?? this.uploadForm.value.categoryId,
          primaryColour: res.primaryColour || this.uploadForm.value.primaryColour,
          coloursCsv: res.detectedColours.join(', '),
          seasonsCsv: res.suggestedSeasons.join(', '),
          occasionsCsv: res.suggestedOccasions.join(', '),
          tagsCsv: res.suggestedTags.join(', ')
        });
      },
      error: (err) => {
        this.analyzing = false;
        this.toast.show(this.toast.extractError(err, 'Could not analyze garment image.'), 'warning');
      }
    });
  }

  submitUpload(): void {
    if (!this.selectedFile || this.uploadForm.invalid) {
      this.uploadForm.markAllAsTouched();
      return;
    }

    const v = this.uploadForm.value;
    const fd = new FormData();
    fd.append('file', this.selectedFile);
    fd.append('name', v.name);
    if (v.categoryId) fd.append('categoryId', String(v.categoryId));
    if (v.brand) fd.append('brand', v.brand);
    if (v.primaryColour) fd.append('primaryColour', v.primaryColour);
    if (v.coloursCsv) fd.append('colours', v.coloursCsv);
    if (v.seasonsCsv) fd.append('seasons', v.seasonsCsv);
    if (v.occasionsCsv) fd.append('occasions', v.occasionsCsv);
    if (v.tagsCsv) fd.append('tags', v.tagsCsv);
    if (v.notes) fd.append('notes', v.notes);
    fd.append('autoAnalyze', 'false');

    this.uploading = true;
    this.wardrobeService.createItem(fd).subscribe({
      next: (created) => {
        this.uploading = false;
        this.showUploadModal = false;
        this.loadItems();
        if (created.backgroundRemoved) {
          this.toast.show('Garment saved with transparent background cutout!', 'success');
        } else {
          this.toast.show(
            created.backgroundRemovalMessage || 'Garment saved to wardrobe.',
            'primary'
          );
        }
      },
      error: (err) => {
        this.uploading = false;
        this.toast.show(this.toast.extractError(err, 'Upload failed.'), 'danger');
      }
    });
  }

  openEditModal(item: ClothingItem): void {
    this.editingItem = item;
    this.showOriginalInEdit = false;
    this.editForm.reset({
      name: item.name,
      categoryId: item.categoryId,
      brand: item.brand || '',
      primaryColour: item.primaryColour || '',
      coloursCsv: item.colours.join(', '),
      seasonsCsv: item.seasons.join(', '),
      occasionsCsv: item.occasions.join(', '),
      tagsCsv: item.tags.join(', '),
      notes: item.notes || ''
    });
  }

  closeEditModal(): void {
    this.editingItem = null;
  }

  onReplaceImage(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file || !this.editingItem) return;

    this.savingEdit = true;
    this.wardrobeService.replaceImage(this.editingItem.id, file).subscribe({
      next: (updated) => {
        this.savingEdit = false;
        this.editingItem = updated;
        this.loadItems();
        this.toast.show('Garment image updated.', 'success');
      },
      error: (err) => {
        this.savingEdit = false;
        this.toast.show(this.toast.extractError(err, 'Failed to replace image.'), 'danger');
      }
    });
  }

  submitEdit(): void {
    if (!this.editingItem || this.editForm.invalid) return;
    const v = this.editForm.value;
    this.savingEdit = true;
    this.wardrobeService
      .updateItem(this.editingItem.id, {
        name: v.name,
        categoryId: v.categoryId,
        brand: v.brand,
        primaryColour: v.primaryColour,
        colours: this.splitCsv(v.coloursCsv),
        seasons: this.splitCsv(v.seasonsCsv),
        occasions: this.splitCsv(v.occasionsCsv),
        tags: this.splitCsv(v.tagsCsv),
        notes: v.notes
      })
      .subscribe({
        next: () => {
          this.savingEdit = false;
          this.editingItem = null;
          this.loadItems();
          this.toast.show('Wardrobe piece updated.', 'success');
        },
        error: (err) => {
          this.savingEdit = false;
          this.toast.show(this.toast.extractError(err, 'Update failed.'), 'danger');
        }
      });
  }

  deleteItem(item: ClothingItem): void {
    if (!confirm(`Remove "${item.name}" from your wardrobe?`)) return;
    this.wardrobeService.deleteItem(item.id).subscribe({
      next: () => {
        this.toast.show('Item removed from wardrobe.', 'success');
        this.loadItems();
      },
      error: (err) => {
        this.toast.show(this.toast.extractError(err, 'Failed to delete item.'), 'danger');
      }
    });
  }

  mediaUrl(url?: string | null): string {
    return resolveMediaUrl(url);
  }

  private splitCsv(raw: string): string[] {
    if (!raw) return [];
    return raw
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
  }
}
