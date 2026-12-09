-- ============================================================================
-- DRESSUP MySQL 8 Relational Database Schema
-- ============================================================================

CREATE DATABASE IF NOT EXISTS dressup
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE dressup;

-- 1. Users
CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL,
  password_hash VARCHAR(255) NULL,
  auth_provider VARCHAR(20) NOT NULL DEFAULT 'LOCAL',
  google_sub VARCHAR(255) NULL,
  profile_photo_url VARCHAR(1024) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_email UNIQUE (email),
  CONSTRAINT uq_users_google_sub UNIQUE (google_sub)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. User Preferences
CREATE TABLE IF NOT EXISTS user_preferences (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  preferred_styles TEXT NULL,
  favourite_colours TEXT NULL,
  default_weather_unit VARCHAR(16) NOT NULL DEFAULT 'CELSIUS',
  try_on_default_photo_url VARCHAR(1024) NULL,
  email_reminders TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_user_preferences_user UNIQUE (user_id),
  CONSTRAINT fk_user_preferences_user FOREIGN KEY (user_id)
    REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Clothing Categories
CREATE TABLE IF NOT EXISTS clothing_categories (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64) NOT NULL,
  slug VARCHAR(64) NOT NULL,
  icon_name VARCHAR(64) NULL,
  display_order INT NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_clothing_categories_name UNIQUE (name),
  CONSTRAINT uq_clothing_categories_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Uploaded Images
CREATE TABLE IF NOT EXISTS uploaded_images (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  original_url VARCHAR(1024) NOT NULL,
  processed_url VARCHAR(1024) NULL,
  storage_provider VARCHAR(32) NOT NULL DEFAULT 'LOCAL',
  cloudinary_public_id VARCHAR(255) NULL,
  processed_public_id VARCHAR(255) NULL,
  background_removed TINYINT(1) NOT NULL DEFAULT 0,
  background_removal_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  background_removal_message VARCHAR(500) NULL,
  mime_type VARCHAR(100) NOT NULL,
  file_size_bytes BIGINT NOT NULL,
  width INT NULL,
  height INT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_uploaded_images_user (user_id),
  CONSTRAINT fk_uploaded_images_user FOREIGN KEY (user_id)
    REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Clothing Items
CREATE TABLE IF NOT EXISTS clothing_items (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  category_id BIGINT NOT NULL,
  uploaded_image_id BIGINT NULL,
  name VARCHAR(160) NOT NULL,
  brand VARCHAR(120) NULL,
  primary_colour VARCHAR(64) NULL,
  colours_json TEXT NULL,
  seasons_json TEXT NULL,
  occasions_json TEXT NULL,
  tags_json TEXT NULL,
  image_url VARCHAR(1024) NOT NULL,
  original_image_url VARCHAR(1024) NOT NULL,
  background_removed TINYINT(1) NOT NULL DEFAULT 0,
  ai_detected TINYINT(1) NOT NULL DEFAULT 0,
  notes TEXT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_clothing_items_user_created (user_id, created_at DESC),
  INDEX idx_clothing_items_user_category (user_id, category_id),
  CONSTRAINT fk_clothing_items_user FOREIGN KEY (user_id)
    REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_clothing_items_category FOREIGN KEY (category_id)
    REFERENCES clothing_categories(id),
  CONSTRAINT fk_clothing_items_image FOREIGN KEY (uploaded_image_id)
    REFERENCES uploaded_images(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Outfits
CREATE TABLE IF NOT EXISTS outfits (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  name VARCHAR(160) NOT NULL,
  occasion VARCHAR(100) NULL,
  season VARCHAR(64) NULL,
  notes TEXT NULL,
  canvas_background VARCHAR(64) NOT NULL DEFAULT '#FFFDF9',
  preview_image_url VARCHAR(1024) NULL,
  is_ai_generated TINYINT(1) NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_outfits_user_created (user_id, created_at DESC),
  CONSTRAINT fk_outfits_user FOREIGN KEY (user_id)
    REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Outfit Items (Canvas Layer Positioning)
CREATE TABLE IF NOT EXISTS outfit_items (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  outfit_id BIGINT NOT NULL,
  clothing_item_id BIGINT NOT NULL,
  position_x DOUBLE NOT NULL DEFAULT 100,
  position_y DOUBLE NOT NULL DEFAULT 100,
  width DOUBLE NOT NULL DEFAULT 180,
  height DOUBLE NOT NULL DEFAULT 180,
  rotation DOUBLE NOT NULL DEFAULT 0,
  z_index INT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_outfit_items_outfit (outfit_id),
  CONSTRAINT fk_outfit_items_outfit FOREIGN KEY (outfit_id)
    REFERENCES outfits(id) ON DELETE CASCADE,
  CONSTRAINT fk_outfit_items_clothing FOREIGN KEY (clothing_item_id)
    REFERENCES clothing_items(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Outfit Calendar
CREATE TABLE IF NOT EXISTS outfit_calendar (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  outfit_id BIGINT NOT NULL,
  planned_date DATE NOT NULL,
  event_title VARCHAR(160) NULL,
  occasion VARCHAR(100) NULL,
  notes TEXT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_outfit_calendar_user_date (user_id, planned_date),
  CONSTRAINT fk_outfit_calendar_user FOREIGN KEY (user_id)
    REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_outfit_calendar_outfit FOREIGN KEY (outfit_id)
    REFERENCES outfits(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed default clothing categories
INSERT IGNORE INTO clothing_categories (name, slug, icon_name, display_order) VALUES
  ('Tops', 'tops', 'shirt-outline', 1),
  ('T-shirts', 't-shirts', 'shirt-outline', 2),
  ('Shirts', 'shirts', 'shirt-outline', 3),
  ('Trousers', 'trousers', 'walk-outline', 4),
  ('Jeans', 'jeans', 'walk-outline', 5),
  ('Shorts', 'shorts', 'sunny-outline', 6),
  ('Dresses', 'dresses', 'sparkles-outline', 7),
  ('Skirts', 'skirts', 'flower-outline', 8),
  ('Jackets', 'jackets', 'layers-outline', 9),
  ('Shoes', 'shoes', 'footsteps-outline', 10),
  ('Accessories', 'accessories', 'diamond-outline', 11),
  ('Bags', 'bags', 'bag-handle-outline', 12);
