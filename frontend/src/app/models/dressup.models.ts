import { environment } from '../../environments/environment';

export interface UserSummary {
  id: number;
  name: string;
  email: string;
  authProvider: string;
  profilePhotoUrl?: string | null;
  preferredStyles: string[];
  favouriteColours: string[];
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInMs: number;
  user: UserSummary;
}

export interface ClothingCategory {
  id: number;
  name: string;
  slug: string;
  iconName: string;
  displayOrder: number;
}

export interface ClothingItem {
  id: number;
  name: string;
  categoryId: number;
  categoryName: string;
  categorySlug: string;
  brand?: string | null;
  primaryColour?: string | null;
  colours: string[];
  seasons: string[];
  occasions: string[];
  tags: string[];
  imageUrl: string;
  originalImageUrl: string;
  backgroundRemoved: boolean;
  backgroundRemovalStatus: string;
  backgroundRemovalMessage?: string | null;
  aiDetected: boolean;
  notes?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface OutfitItemRequest {
  clothingItemId: number;
  positionX: number;
  positionY: number;
  width: number;
  height: number;
  rotation: number;
  zIndex: number;
}

export interface OutfitItem {
  id: number;
  clothingItemId: number;
  clothingName: string;
  categoryName: string;
  primaryColour?: string | null;
  imageUrl: string;
  backgroundRemoved: boolean;
  positionX: number;
  positionY: number;
  width: number;
  height: number;
  rotation: number;
  zIndex: number;
}

export interface OutfitRequest {
  name: string;
  occasion?: string | null;
  season?: string | null;
  notes?: string | null;
  canvasBackground?: string | null;
  aiGenerated: boolean;
  items: OutfitItemRequest[];
}

export interface Outfit {
  id: number;
  name: string;
  occasion?: string | null;
  season?: string | null;
  notes?: string | null;
  canvasBackground: string;
  previewImageUrl?: string | null;
  aiGenerated: boolean;
  items: OutfitItem[];
  createdAt: string;
  updatedAt: string;
}

export interface AiRecommendationRequest {
  occasion?: string;
  weather?: string;
  preferredStyle?: string;
  colourPreference?: string;
  budget?: string;
  formalityLevel?: string;
}

export interface AiOutfitSuggestion {
  title: string;
  occasion: string;
  styleSummary: string;
  reasoning: string;
  clothingItemIds: number[];
  matchedItems: ClothingItem[];
  suggestedAccessories: string[];
  alternativeTip: string;
}

export interface AiRecommendationResponse {
  aiConfigured: boolean;
  mode: string;
  providerMessage: string;
  suggestions: AiOutfitSuggestion[];
}

export interface AiAnalyzeClothingResponse {
  aiConfigured: boolean;
  mode: string;
  providerMessage: string;
  suggestedName: string;
  suggestedCategoryId?: number | null;
  suggestedCategoryName: string;
  primaryColour: string;
  detectedColours: string[];
  suggestedSeasons: string[];
  suggestedOccasions: string[];
  suggestedTags: string[];
}

export interface CalendarEntryRequest {
  outfitId: number;
  plannedDate: string;
  eventTitle?: string | null;
  occasion?: string | null;
  notes?: string | null;
}

export interface CalendarEntry {
  id: number;
  plannedDate: string;
  eventTitle?: string | null;
  occasion?: string | null;
  notes?: string | null;
  outfit: Outfit;
  createdAt: string;
  updatedAt: string;
}

export interface TryOnResponse {
  providerConfigured: boolean;
  providerName: string;
  status: string;
  setupMessage: string;
  personPhotoUrl: string;
  generatedPreviewUrl?: string | null;
  selectedItems: ClothingItem[];
}

export interface Profile {
  id: number;
  name: string;
  email: string;
  authProvider: string;
  profilePhotoUrl?: string | null;
  preferredStyles: string[];
  favouriteColours: string[];
  defaultWeatherUnit: string;
  tryOnDefaultPhotoUrl?: string | null;
  emailReminders: boolean;
  totalClothingItems: number;
  totalOutfits: number;
  createdAt: string;
}

export interface ProfileUpdateRequest {
  name: string;
  preferredStyles: string[];
  favouriteColours: string[];
  defaultWeatherUnit?: string;
  emailReminders?: boolean;
}

export interface DashboardSummary {
  userName: string;
  totalWardrobeItems: number;
  totalSavedOutfits: number;
  plannedThisWeek: number;
  recentlyAddedClothes: ClothingItem[];
  recentlyCreatedOutfits: Outfit[];
  todaysOutfit?: CalendarEntry | null;
  stylistPreview: AiRecommendationResponse;
}

export function resolveMediaUrl(url?: string | null): string {
  if (!url) return '';
  if (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('data:')) {
    return url;
  }
  return `${environment.mediaBaseUrl}${url}`;
}
