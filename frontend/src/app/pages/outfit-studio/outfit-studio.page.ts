import { Component, ElementRef, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { IonicModule } from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  addOutline,
  trashOutline,
  saveOutline,
  layersOutline,
  arrowUpOutline,
  arrowDownOutline,
  refreshOutline,
  colorPaletteOutline,
  sparklesOutline
} from 'ionicons/icons';
import { WardrobeService } from '../../services/wardrobe.service';
import { OutfitService } from '../../services/outfit.service';
import { ClothingItem, Outfit, resolveMediaUrl } from '../../models/dressup.models';
import { ToastService } from '../../shared/toast/toast.service';

interface CanvasLayer {
  uid: string;
  clothingItem: ClothingItem;
  x: number;
  y: number;
  width: number;
  height: number;
  rotation: number;
  zIndex: number;
}

@Component({
  selector: 'app-outfit-studio-page',
  standalone: true,
  imports: [CommonModule, FormsModule, IonicModule],
  template: `
    <div class="studio-page">
      <header class="page-header">
        <div>
          <span class="kicker">VISUAL STYLING WORKSPACE</span>
          <h1>Outfit Studio</h1>
          <p class="subtitle">Drag clothes from your closet onto the canvas, resize, layer, and save your lookbook.</p>
        </div>
        <div class="header-actions">
          <button type="button" class="pill-btn pill-btn-outline" (click)="newBlankCanvas()">
            <ion-icon name="refresh-outline"></ion-icon>
            New Canvas
          </button>
          <button type="button" class="pill-btn pill-btn-primary" (click)="saveOutfit()" [disabled]="saving">
            <ion-icon name="save-outline"></ion-icon>
            {{ saving ? 'Saving...' : (editingOutfitId ? 'Update Outfit' : 'Save Outfit') }}
          </button>
        </div>
      </header>

      <div class="studio-workspace">
        <!-- Left: Wardrobe Picker -->
        <aside class="closet-drawer dressup-card">
          <div class="drawer-head">
            <h3>Your Wardrobe</h3>
            <span class="tag-chip pink">{{ wardrobe.length }}</span>
          </div>

          <input
            type="text"
            class="dressup-input"
            [(ngModel)]="wardrobeSearch"
            placeholder="Filter garments..."
          />

          <div class="drawer-list" *ngIf="filteredWardrobe.length > 0; else emptyCloset">
            <div
              class="drawer-item checker-bg"
              *ngFor="let item of filteredWardrobe"
              draggable="true"
              (dragstart)="onPaletteDragStart($event, item)"
              (click)="addToCanvas(item)"
              title="Click or drag onto canvas"
            >
              <img [src]="mediaUrl(item.imageUrl)" [alt]="item.name" />
              <div class="drawer-item-info">
                <strong>{{ item.name }}</strong>
                <span>{{ item.categoryName }}</span>
              </div>
              <ion-icon name="add-outline"></ion-icon>
            </div>
          </div>

          <ng-template #emptyCloset>
            <div class="drawer-empty">
              <p>Upload pieces in My Wardrobe to compose outfits here.</p>
            </div>
          </ng-template>
        </aside>

        <!-- Center: Interactive Canvas -->
        <section class="canvas-column">
          <div class="canvas-toolbar dressup-card">
            <div class="bg-swatches">
              <span class="toolbar-label">Canvas:</span>
              <button
                type="button"
                *ngFor="let bg of canvasBackgrounds"
                class="swatch-btn"
                [style.background]="bg.hex"
                [class.active]="canvasBackground === bg.hex"
                [title]="bg.label"
                (click)="canvasBackground = bg.hex"
              ></button>
            </div>

            <div class="layer-controls" *ngIf="selectedLayer">
              <span class="toolbar-label">{{ selectedLayer.clothingItem.name }}</span>
              <label class="range-ctl">
                Size
                <input type="range" min="90" max="320" [(ngModel)]="selectedLayer.width" (ngModelChange)="syncHeight($event)" />
              </label>
              <label class="range-ctl">
                Rotate
                <input type="range" min="-45" max="45" [(ngModel)]="selectedLayer.rotation" />
              </label>
              <button type="button" class="mini-btn" (click)="bringForward(selectedLayer)" title="Bring forward">
                <ion-icon name="arrow-up-outline"></ion-icon>
              </button>
              <button type="button" class="mini-btn" (click)="sendBackward(selectedLayer)" title="Send backward">
                <ion-icon name="arrow-down-outline"></ion-icon>
              </button>
              <button type="button" class="mini-btn danger" (click)="removeLayer(selectedLayer)" title="Remove from canvas">
                <ion-icon name="trash-outline"></ion-icon>
              </button>
            </div>
          </div>

          <div
            #canvasEl
            class="outfit-canvas dressup-card"
            [style.background]="canvasBackground"
            (dragover)="onCanvasDragOver($event)"
            (drop)="onCanvasDrop($event)"
            (pointermove)="onPointerMove($event)"
            (pointerup)="onPointerUp()"
            (pointerleave)="onPointerUp()"
            (click)="selectedUid = null"
          >
            <div class="canvas-empty-hint" *ngIf="layers.length === 0">
              <ion-icon name="color-palette-outline"></ion-icon>
              <h3>Drag clothes here or click items from the left drawer</h3>
              <p>Arrange, layer, resize, and rotate transparent pieces into your editorial look.</p>
            </div>

            <div
              *ngFor="let layer of layers"
              class="canvas-layer"
              [class.selected]="selectedUid === layer.uid"
              [style.left.px]="layer.x"
              [style.top.px]="layer.y"
              [style.width.px]="layer.width"
              [style.height.px]="layer.height"
              [style.zIndex]="layer.zIndex"
              [style.transform]="'rotate(' + layer.rotation + 'deg)'"
              (pointerdown)="startMove($event, layer)"
              (click)="$event.stopPropagation(); selectedUid = layer.uid"
            >
              <img [src]="mediaUrl(layer.clothingItem.imageUrl)" [alt]="layer.clothingItem.name" draggable="false" />
              <div class="layer-badge" *ngIf="selectedUid === layer.uid">
                {{ layer.clothingItem.categoryName }} · z{{ layer.zIndex }}
              </div>
            </div>
          </div>
        </section>

        <!-- Right: Outfit Metadata & Saved Outfits -->
        <aside class="meta-column">
          <div class="dressup-card meta-card">
            <h3>Outfit Details</h3>

            <div>
              <label class="field-label">Outfit Name *</label>
              <input type="text" class="dressup-input" [(ngModel)]="outfitName" placeholder="e.g. Parisian Brunch Look" />
            </div>

            <div>
              <label class="field-label">Occasion</label>
              <select class="dressup-select" [(ngModel)]="outfitOccasion">
                <option value="Casual">Casual</option>
                <option value="Work">Work</option>
                <option value="Brunch">Brunch</option>
                <option value="Date Night">Date Night</option>
                <option value="Party">Party</option>
                <option value="Formal">Formal</option>
                <option value="Travel">Travel</option>
              </select>
            </div>

            <div>
              <label class="field-label">Season</label>
              <select class="dressup-select" [(ngModel)]="outfitSeason">
                <option value="All Season">All Season</option>
                <option value="Spring">Spring</option>
                <option value="Summer">Summer</option>
                <option value="Autumn">Autumn</option>
                <option value="Winter">Winter</option>
              </select>
            </div>

            <div>
              <label class="field-label">Styling Notes</label>
              <textarea rows="3" class="dressup-textarea" [(ngModel)]="outfitNotes" placeholder="Accessories, shoes, or layering reminders..."></textarea>
            </div>
          </div>

          <div class="dressup-card saved-card">
            <div class="drawer-head">
              <h3>Saved Outfits</h3>
              <span class="tag-chip lavender">{{ savedOutfits.length }}</span>
            </div>

            <div class="saved-list" *ngIf="savedOutfits.length > 0; else noSaved">
              <div class="saved-row" *ngFor="let o of savedOutfits" [class.active]="editingOutfitId === o.id">
                <div class="saved-thumb" [style.background]="o.canvasBackground" (click)="loadOutfitOntoCanvas(o)">
                  <img *ngFor="let piece of o.items | slice:0:3" [src]="mediaUrl(piece.imageUrl)" [alt]="piece.clothingName" />
                </div>
                <div class="saved-info" (click)="loadOutfitOntoCanvas(o)">
                  <strong>{{ o.name }}</strong>
                  <span>{{ o.occasion || 'Everyday' }} · {{ o.items.length }} pcs</span>
                </div>
                <button type="button" class="mini-btn danger" (click)="deleteSavedOutfit(o)" title="Delete outfit">
                  <ion-icon name="trash-outline"></ion-icon>
                </button>
              </div>
            </div>

            <ng-template #noSaved>
              <p class="muted-text">Your saved outfits will appear here.</p>
            </ng-template>
          </div>
        </aside>
      </div>
    </div>
  `,
  styleUrls: ['./outfit-studio.page.scss']
})
export class OutfitStudioPage implements OnInit {
  @ViewChild('canvasEl') canvasRef?: ElementRef<HTMLDivElement>;

  wardrobe: ClothingItem[] = [];
  savedOutfits: Outfit[] = [];
  wardrobeSearch = '';

  layers: CanvasLayer[] = [];
  selectedUid: string | null = null;
  draggingUid: string | null = null;
  dragOffsetX = 0;
  dragOffsetY = 0;

  editingOutfitId: number | null = null;
  outfitName = '';
  outfitOccasion = 'Casual';
  outfitSeason = 'All Season';
  outfitNotes = '';
  canvasBackground = '#FFFDF9';
  saving = false;

  readonly canvasBackgrounds = [
    { label: 'Warm Cream', hex: '#FFFDF9' },
    { label: 'Blush Tint', hex: '#FFF1F6' },
    { label: 'Lavender Mist', hex: '#F5F0FF' },
    { label: 'Soft Peach', hex: '#FFF3EB' },
    { label: 'Butter Cream', hex: '#FFFBE6' }
  ];

  constructor(
    private wardrobeService: WardrobeService,
    private outfitService: OutfitService,
    private toast: ToastService,
    private route: ActivatedRoute
  ) {
    addIcons({
      addOutline,
      trashOutline,
      saveOutline,
      layersOutline,
      arrowUpOutline,
      arrowDownOutline,
      refreshOutline,
      colorPaletteOutline,
      sparklesOutline
    });
  }

  ngOnInit(): void {
    this.wardrobeService.listItems().subscribe({
      next: (items) => {
        this.wardrobe = items;
        this.route.queryParams.subscribe((params) => {
          const itemIds = params['items'];
          if (itemIds && this.wardrobe.length > 0 && this.layers.length === 0) {
            const ids = String(itemIds)
              .split(',')
              .map((n) => Number(n.trim()))
              .filter(Boolean);
            ids.forEach((id) => {
              const found = this.wardrobe.find((w) => w.id === id);
              if (found) this.addToCanvas(found);
            });
          }
        });
      }
    });

    this.loadSavedOutfits();
  }

  get filteredWardrobe(): ClothingItem[] {
    const q = this.wardrobeSearch.trim().toLowerCase();
    if (!q) return this.wardrobe;
    return this.wardrobe.filter(
      (i) =>
        i.name.toLowerCase().includes(q) ||
        i.categoryName.toLowerCase().includes(q) ||
        (i.primaryColour && i.primaryColour.toLowerCase().includes(q))
    );
  }

  get selectedLayer(): CanvasLayer | undefined {
    return this.layers.find((l) => l.uid === this.selectedUid);
  }

  loadSavedOutfits(): void {
    this.outfitService.listOutfits().subscribe({
      next: (outfits) => {
        this.savedOutfits = outfits;
        const targetId = Number(this.route.snapshot.queryParams['outfitId']);
        if (targetId && !this.editingOutfitId) {
          const match = outfits.find((o) => o.id === targetId);
          if (match) this.loadOutfitOntoCanvas(match);
        }
      }
    });
  }

  onPaletteDragStart(event: DragEvent, item: ClothingItem): void {
    event.dataTransfer?.setData('text/plain', String(item.id));
  }

  onCanvasDragOver(event: DragEvent): void {
    event.preventDefault();
  }

  onCanvasDrop(event: DragEvent): void {
    event.preventDefault();
    const idRaw = event.dataTransfer?.getData('text/plain');
    if (!idRaw) return;
    const item = this.wardrobe.find((w) => w.id === Number(idRaw));
    if (!item || !this.canvasRef) return;

    const rect = this.canvasRef.nativeElement.getBoundingClientRect();
    const x = Math.max(10, event.clientX - rect.left - 85);
    const y = Math.max(10, event.clientY - rect.top - 85);
    this.addToCanvas(item, x, y);
  }

  addToCanvas(item: ClothingItem, x?: number, y?: number): void {
    const idx = this.layers.length;
    const posX = x ?? 60 + (idx % 3) * 145;
    const posY = y ?? 45 + Math.floor(idx / 3) * 155;
    const maxZ = this.layers.reduce((m, l) => Math.max(m, l.zIndex), 0);
    const layer: CanvasLayer = {
      uid: `${item.id}-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      clothingItem: item,
      x: posX,
      y: posY,
      width: 170,
      height: 170,
      rotation: 0,
      zIndex: maxZ + 1
    };
    this.layers = [...this.layers, layer];
    this.selectedUid = layer.uid;
  }

  startMove(event: PointerEvent, layer: CanvasLayer): void {
    event.stopPropagation();
    this.selectedUid = layer.uid;
    this.draggingUid = layer.uid;
    if (!this.canvasRef) return;
    const rect = this.canvasRef.nativeElement.getBoundingClientRect();
    this.dragOffsetX = event.clientX - rect.left - layer.x;
    this.dragOffsetY = event.clientY - rect.top - layer.y;
  }

  onPointerMove(event: PointerEvent): void {
    if (!this.draggingUid || !this.canvasRef) return;
    const layer = this.layers.find((l) => l.uid === this.draggingUid);
    if (!layer) return;
    const rect = this.canvasRef.nativeElement.getBoundingClientRect();
    layer.x = Math.max(0, Math.min(rect.width - layer.width, event.clientX - rect.left - this.dragOffsetX));
    layer.y = Math.max(0, Math.min(rect.height - layer.height, event.clientY - rect.top - this.dragOffsetY));
  }

  onPointerUp(): void {
    this.draggingUid = null;
  }

  syncHeight(newWidth: number): void {
    if (this.selectedLayer) {
      this.selectedLayer.height = newWidth;
    }
  }

  bringForward(layer: CanvasLayer): void {
    layer.zIndex += 1;
  }

  sendBackward(layer: CanvasLayer): void {
    layer.zIndex = Math.max(1, layer.zIndex - 1);
  }

  removeLayer(layer: CanvasLayer): void {
    this.layers = this.layers.filter((l) => l.uid !== layer.uid);
    if (this.selectedUid === layer.uid) this.selectedUid = null;
  }

  newBlankCanvas(): void {
    this.editingOutfitId = null;
    this.layers = [];
    this.selectedUid = null;
    this.outfitName = '';
    this.outfitOccasion = 'Casual';
    this.outfitSeason = 'All Season';
    this.outfitNotes = '';
    this.canvasBackground = '#FFFDF9';
  }

  loadOutfitOntoCanvas(outfit: Outfit): void {
    this.editingOutfitId = outfit.id;
    this.outfitName = outfit.name;
    this.outfitOccasion = outfit.occasion || 'Casual';
    this.outfitSeason = outfit.season || 'All Season';
    this.outfitNotes = outfit.notes || '';
    this.canvasBackground = outfit.canvasBackground || '#FFFDF9';

    this.layers = outfit.items.map((oi, i) => ({
      uid: `loaded-${oi.id}-${i}`,
      clothingItem: {
        id: oi.clothingItemId,
        name: oi.clothingName,
        categoryId: 0,
        categoryName: oi.categoryName,
        categorySlug: '',
        primaryColour: oi.primaryColour,
        colours: [],
        seasons: [],
        occasions: [],
        tags: [],
        imageUrl: oi.imageUrl,
        originalImageUrl: oi.imageUrl,
        backgroundRemoved: oi.backgroundRemoved,
        backgroundRemovalStatus: oi.backgroundRemoved ? 'COMPLETED' : 'UNAVAILABLE',
        aiDetected: false,
        createdAt: '',
        updatedAt: ''
      },
      x: oi.positionX,
      y: oi.positionY,
      width: oi.width,
      height: oi.height,
      rotation: oi.rotation,
      zIndex: oi.zIndex
    }));
    this.selectedUid = this.layers[0]?.uid ?? null;
  }

  saveOutfit(): void {
    if (!this.outfitName.trim()) {
      this.toast.show('Please enter an outfit name before saving.', 'warning');
      return;
    }
    if (this.layers.length === 0) {
      this.toast.show('Add at least one clothing piece onto the canvas.', 'warning');
      return;
    }

    const payload = {
      name: this.outfitName.trim(),
      occasion: this.outfitOccasion,
      season: this.outfitSeason,
      notes: this.outfitNotes,
      canvasBackground: this.canvasBackground,
      aiGenerated: false,
      items: this.layers.map((l) => ({
        clothingItemId: l.clothingItem.id,
        positionX: Math.round(l.x),
        positionY: Math.round(l.y),
        width: Math.round(l.width),
        height: Math.round(l.height),
        rotation: Math.round(l.rotation),
        zIndex: l.zIndex
      }))
    };

    this.saving = true;
    const req$ = this.editingOutfitId
      ? this.outfitService.updateOutfit(this.editingOutfitId, payload)
      : this.outfitService.createOutfit(payload);

    req$.subscribe({
      next: (saved) => {
        this.saving = false;
        this.editingOutfitId = saved.id;
        this.loadSavedOutfits();
        this.toast.show(`Outfit "${saved.name}" saved!`, 'success');
      },
      error: (err) => {
        this.saving = false;
        this.toast.show(this.toast.extractError(err, 'Could not save outfit.'), 'danger');
      }
    });
  }

  deleteSavedOutfit(outfit: Outfit): void {
    if (!confirm(`Delete outfit "${outfit.name}"?`)) return;
    this.outfitService.deleteOutfit(outfit.id).subscribe({
      next: () => {
        if (this.editingOutfitId === outfit.id) this.newBlankCanvas();
        this.loadSavedOutfits();
        this.toast.show('Outfit deleted.', 'success');
      },
      error: (err) => {
        this.toast.show(this.toast.extractError(err, 'Failed to delete outfit.'), 'danger');
      }
    });
  }

  mediaUrl(url?: string | null): string {
    return resolveMediaUrl(url);
  }
}
