# DRESSUP — AI-Powered Personal Digital Wardrobe & Outfit Planner

DRESSUP is a full-stack digital wardrobe, visual outfit canvas, AI personal stylist, outfit calendar, and virtual try-on web and mobile application built with **Angular 19 + Ionic 8 + Capacitor 7**, **Java 21 + Spring Boot 3.4**, and **MySQL 8**.

---

## Project Structure

```text
DRESSUP/
  frontend/                 # Angular + TypeScript + Ionic + Capacitor Android
    src/app/
      core/                 # Route guards & JWT HTTP interceptor
      models/               # TypeScript domain models & media URL resolver
      pages/                # Auth, Dashboard, Wardrobe, Outfit Studio, AI Stylist, Calendar, Try-On, Profile
      services/             # REST API services (Auth, Wardrobe, Outfit, AI, Calendar, TryOn, Profile, Dashboard)
      shared/               # Responsive editorial shell & toast service
    src/environments/       # Dev & prod environment configuration
  backend/                  # Java 21 + Spring Boot 3.4 + Spring Security + JPA
    src/main/java/com/dressup/
      config/               # Security, CORS, HTTP client, category seeder
      controller/           # REST controllers for all APIs
      dto/                  # Validated request & response DTOs
      entity/               # JPA entities mapped to MySQL 8 schema
      exception/            # Global REST exception handler
      repository/           # Spring Data JPA repositories
      security/             # JWT service, filter, UserDetailsService
      service/              # Business logic, Gemini AI, background removal, try-on, Cloudinary/local storage
    src/main/resources/
      application.yml
  database/
    schema.sql              # MySQL 8 DDL + 12 seeded clothing categories
  .env.example              # Environment variable template
  README.md
```

---

## Prerequisites (Windows)

- **Java 21** (OpenJDK / Oracle JDK 21)
- **Apache Maven 3.9+** (or the included Maven wrapper / `C:\Tools\apache-maven-...`)
- **Node.js 20+** and **npm 10+**
- **MySQL 8.x** (`MYSQL84` or `MYSQL80` Windows service running on port `3306`)

---

## 1. Environment Variables Setup

1. Copy `.env.example` to `.env` in `DRESSUP/`:
   ```powershell
   cd C:\Users\fake1\.gemini\antigravity\scratch\DRESSUP
   Copy-Item .env.example .env
   ```
2. Edit `.env` and fill in:
   - **`DB_PASSWORD`**: Your MySQL `root` (or dedicated app user) password.
   - **`JWT_SECRET`**: Generate a strong random 64+ character Base64 secret:
     ```powershell
     [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }) -as [byte[]])
     ```
   - **Optional External Services** (DRESSUP degrades gracefully and transparently when omitted):
     - **`GEMINI_API_KEY`**: Enables Gemini image clothing classification and personalized outfit recommendations. If omitted, DRESSUP uses deterministic pixel colour analysis for uploads and clearly marks AI Stylist as **Demo Mode**.
     - **`REMOVE_BG_API_KEY`** (`BACKGROUND_REMOVAL_PROVIDER=REMOVE_BG`): Enables automatic transparent PNG cutouts via remove.bg. If omitted, DRESSUP saves the original image honestly without faking background removal.
     - **`CLOUDINARY_CLOUD_NAME` / `CLOUDINARY_API_KEY` / `CLOUDINARY_API_SECRET`**: Enables cloud image hosting via Cloudinary. If omitted, images are stored securely on disk under `./uploads` and served via `/api/uploads/{filename}`.
     - **`GOOGLE_CLIENT_ID`**: Enables Google Sign-In (also set `googleClientId` in `frontend/src/environments/environment.ts`).
     - **`TRYON_PROVIDER` & `TRYON_API_KEY`**: Enables external virtual try-on generation (e.g., `FASHN` / `REPLICATE`). If omitted, Virtual Try-On displays a clear setup notice and an interactive overlay preview.

---

## 2. Database Setup (MySQL 8)

Ensure the MySQL Windows service is running:
```powershell
Get-Service *mysql*
# If stopped (in an elevated PowerShell):
Start-Service MYSQL84
```

Initialize the `dressup` database and seed the 12 clothing categories:
```powershell
mysql -u root -p < C:\Users\fake1\.gemini\antigravity\scratch\DRESSUP\database\schema.sql
```
*(Spring Boot also sets `createDatabaseIfNotExist=true`, `ddl-auto: update`, and runs `CategorySeeder` on startup to guarantee all 12 categories exist.)*

---

## 3. Running the Backend (Spring Boot)

```powershell
cd C:\Users\fake1\.gemini\antigravity\scratch\DRESSUP\backend
mvn clean test
mvn spring-boot:run
```
The backend API starts on `http://localhost:8080`. Health check: `GET http://localhost:8080/api/health`.

> **Note:** If your global `mvn` wrapper needs `MAVEN_HOME` explicitly on Windows, run:
> `$env:MAVEN_HOME="C:\Users\fake1\.m2\wrapper\dists\apache-maven-3.10.2-bin\52rb6p36hsf7shr1q6d1tp6eph\apache-maven-3.10.2"; & "$env:MAVEN_HOME\bin\mvn.cmd" spring-boot:run`

---

## 4. Running the Frontend (Angular + Ionic)

```powershell
cd C:\Users\fake1\.gemini\antigravity\scratch\DRESSUP\frontend
npm install
npm start
```
Open `http://localhost:4200` in your browser. Development API requests to `/api/*` are proxied automatically to `http://localhost:8080` via `proxy.conf.json`.

### Production Build & Capacitor Android Sync
```powershell
cd C:\Users\fake1\.gemini\antigravity\scratch\DRESSUP\frontend
npm run build
npx cap add android
npx cap sync android
```

---

## 5. REST API Reference

| Area | Method & Path | Description |
| :--- | :--- | :--- |
| **Auth** | `POST /api/auth/signup` | Register user (BCrypt password hashing, returns JWT) |
| **Auth** | `POST /api/auth/login` | Email/password login (returns JWT) |
| **Auth** | `POST /api/auth/google` | Verify Google ID token and issue JWT |
| **Dashboard** | `GET /api/dashboard` | Summary counts, today's outfit, recent items/outfits, stylist preview |
| **Wardrobe** | `GET /api/wardrobe/categories` | List the 12 seeded clothing categories |
| **Wardrobe** | `GET /api/wardrobe` | List user's items (filters: `search`, `categoryId`, `colour`, `season`, `occasion`) |
| **Wardrobe** | `POST /api/wardrobe` | Multipart upload + optional AI analysis + background removal |
| **Wardrobe** | `GET /api/wardrobe/{id}` | Get single garment owned by current user |
| **Wardrobe** | `PUT /api/wardrobe/{id}` | Update garment details |
| **Wardrobe** | `PUT /api/wardrobe/{id}/image` | Replace garment image & re-run background removal |
| **Wardrobe** | `DELETE /api/wardrobe/{id}` | Delete garment |
| **Outfits** | `GET /api/outfits` | List user's saved outfits |
| **Outfits** | `GET /api/outfits/{id}` | Get outfit with positioned canvas layers |
| **Outfits** | `POST /api/outfits` | Create outfit from canvas items |
| **Outfits** | `PUT /api/outfits/{id}` | Update outfit & canvas layout |
| **Outfits** | `DELETE /api/outfits/{id}` | Delete outfit |
| **AI** | `POST /api/ai/analyze-clothing` | Analyze uploaded garment photo via Gemini (or pixel fallback) |
| **AI** | `POST /api/ai/recommendations` | Generate 3 outfit recommendations from user's wardrobe |
| **Calendar** | `GET /api/calendar?year=2026&month=12` | List scheduled outfits for month or all dates |
| **Calendar** | `POST /api/calendar` | Assign outfit to a date |
| **Calendar** | `PUT /api/calendar/{id}` | Update scheduled outfit/date/event |
| **Calendar** | `DELETE /api/calendar/{id}` | Delete scheduled entry |
| **Try-On** | `POST /api/try-on` | Upload user photo + selected item IDs for virtual try-on |
| **Profile** | `GET /api/profile` | Get user profile, styles, favourite colours, stats |
| **Profile** | `PUT /api/profile` | Update user name and style preferences |
| **Profile** | `POST /api/profile/photo` | Upload profile avatar photo |

---

## Troubleshooting

- **MySQL Access Denied (`ERROR 1045`)**: Ensure `DB_PASSWORD` in `.env` matches your MySQL `root` password (or create a dedicated `dressup` MySQL user).
- **CORS Errors**: Verify `CORS_ALLOWED_ORIGINS` in `.env` includes the exact origin (`http://localhost:4200`).
- **401 Unauthorized after Backend Restart**: If `JWT_SECRET` is not set in `.env`, the backend generates a fresh ephemeral signing key on each boot for local dev safety. Set `JWT_SECRET` in `.env` to keep sessions valid across restarts.
- **Background Removal / AI / Try-On showing Setup / Demo banners**: These features explicitly report when `REMOVE_BG_API_KEY`, `GEMINI_API_KEY`, or `TRYON_API_KEY` are not configured rather than faking results. Add your keys in `.env` and restart the backend.
