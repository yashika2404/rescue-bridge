# Rescue Bridge - Project Progress Tracker

Last Updated: 2026-12-09

## Overview
Intelligent Community Assistance & Emergency Response Coordination Platform built with React (Vite + Tailwind CSS + Leaflet + Recharts), Java Spring Boot, WebSocket, and MySQL.

## Completed Modules
- [x] Environment inspection & project structure (`lifesync/backend`, `lifesync/frontend`, `lifesync/database`)
- [x] Backend Maven configuration (`backend/pom.xml` with Spring Boot 3.4.1, Java 21 release target, MySQL, H2, JJWT 0.12.6, WebSocket, Springdoc OpenAPI)
- [x] MySQL database schema (`database/schema.sql`, `database/seed.sql`) & 16 normalized JPA entities
- [x] Authentication & Role-Based Access Control (`BCryptPasswordEncoder`, JWT bearer filter, `CITIZEN` / `VOLUNTEER` / `ADMIN` RBAC)
- [x] Emergency Management & Configurable Duplicate-Report Detection (`250m` / `30 min`)
- [x] Intelligent Volunteer Matching Engine (10-step algorithm with configurable `40% / 30% / 20% / 10%` scoring + explainable breakdown)
- [x] Automatic Reassignment System (instant rejection reassignment + `@Scheduled` timeout reassignment with `PESSIMISTIC_WRITE` lock)
- [x] Blood Donor Discovery Module (8 blood groups, configurable `90-day` interval check, medical disclaimer, consent-gated contact disclosure)
- [x] Emergency Transport Module (pickup/destination mapping, distance calculation, driver discovery, EMS distinction disclaimer)
- [x] Real-Time Notification System (STOMP WebSocket `/ws` + DB polling fallback + optional FCM service)
- [x] Optional Gemini AI Integration (`GeminiAiService` with deterministic rule-based fallback when `GEMINI_API_KEY` is blank)
- [x] Admin Governance, Recharts Analytics, Geospatial Heatmap & Audit Logs (`100%` database-derived metrics)
- [x] Complete React Frontend (15 pages including Landing, Login, Register, Citizen/Volunteer/Admin Dashboards, Report, Tracking, Blood Donors, Transport, Volunteer Management, Analytics & Heatmap, Profile, Notifications)
- [x] Automated JUnit 5 + Mockito + `@SpringBootTest` MockMvc Integration Tests (`3/3` tests passing)
- [x] Frontend Vite Production Build (`npm run build` succeeding via `@rollup/wasm-node`)
- [x] Comprehensive `README.md`, `.env.example`, `.gitignore`
- [x] Render Cloud Deployment Blueprint (`render.yaml`, `backend/Dockerfile`, `backend/.dockerignore`, `application-prod.yml`, PostgreSQL driver, Render CORS/WebSocket & frontend URL wiring)

## Key Implementation Decisions
1. **Java Compilation & Mockito on JDK 25**: The machine has JDK 25.0.2 installed. `pom.xml` compiles with `--release 21` and passes Mockito as `-javaagent` + `-Dnet.bytebuddy.experimental=true` in `maven-surefire-plugin` so unit and integration tests run cleanly without JVM self-attach warnings or blocks.
2. **Frontend Bundling on Windows Smart App Control**: Windows Application Control blocks native unsigned `.node` binaries (`rollup.win32-x64-msvc.node`). `frontend/package.json` overrides `rollup` to `@rollup/wasm-node`, enabling clean `vite build` execution across Windows environments.
3. **Database**: MySQL 8.0 service (`MySQL80`) is active on `localhost:3306` and prompts for the local `root` password. Automated tests use H2 in `MODE=MySQL` so tests run self-contained.

## Configuration Requirements
- [x] MySQL 8.0 (`MySQL80`, version `8.0.45`) verified running on `127.0.0.1:3306`.
- [x] Gitignored `.env` created in project root with local MySQL credentials; `.gitignore` verified excluding `.env`.
- [x] `application.yml` updated with `spring.config.import` to load root `.env` automatically.
- [x] `lifesync_db` schema applied (`database/schema.sql`) and verified (`17` InnoDB tables created and accessed cleanly).
- Optional: set `GEMINI_API_KEY` and `FIREBASE_ENABLED=true` + `FIREBASE_SERVER_KEY` in `.env` (rule-based AI fallback and STOMP WebSocket + DB polling remain active when omitted).

## Live Verification & Browser QA Results
- **Live End-to-End API Verification against MySQL 8.0 (`lifesync_db`)**: PASSED
  - Backend `/api/health` (`8080`) and Vite -> Backend proxy (`/api/health` via `5173`) verified.
  - Seeded logins (`admin@rescuebridge.org`, `citizen@rescuebridge.org`, `volunteer1@rescuebridge.org`, `volunteer2@rescuebridge.org`) and fresh Citizen/Volunteer registrations verified.
  - Duplicate email `409 Conflict` and RBAC `403 Forbidden` verified (added `RestAccessDeniedHandler` in `SecurityConfig.java` so live Tomcat returns JSON `403` cleanly instead of forwarding to `/error`).
  - Admin volunteer verification -> Emergency report -> Weighted matching (`97.26` score) -> Volunteer rejection -> Automatic reassignment (`Attempt #2`) -> Accept -> `IN_PROGRESS` -> `COMPLETED` (`RESOLVED`) -> Citizen feedback (`5/5`) verified.
  - Blood donor discovery (`O+`), blood request creation, consent-gated contact disclosure, emergency transport request (`LS-TR-B3F562`), notifications (`8` generated), and live Admin analytics (`totalEmergencies=1`, `resolved=1`) verified.
- **Browser UI Inspection (`http://127.0.0.1:5173/`)**: PASSED across all Public, Citizen, Volunteer, and Admin pages
  - Inspected `/`, `/login`, `/register`, `/citizen/dashboard`, `/emergencies/report`, `/emergencies`, `/emergencies/1`, `/blood-donors`, `/transport`, `/notifications`, `/profile`, `/volunteer/dashboard`, `/volunteer/profile`, `/admin/dashboard`, `/admin/volunteers`, `/analytics`.
  - Fixed `GET /api/blood-donors/profile/me` to return `200 OK` (`data: null`) instead of `404` when a user has no donor profile yet, and updated `EmergencyTrackingPage.jsx` to display the completed volunteer's match score card on resolved emergencies. Re-verified both in the browser with zero failed API calls and zero console errors.

## Current Errors
- None.

## Latest Successful Build Status
- **Backend Tests & Package (`mvn package -o`)**: PASSED (`Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`; built `backend/target/lifesync-backend-1.0.0.jar`).
- **Frontend UI Redesign & Browser Verification (`http://localhost:5173/`)**: PASSED
  - Upgraded entire React frontend to Deep Navy (`#101D35`), Royal Blue (`#2563EB`), Teal (`#0D9488`), and Soft Background (`#F5F7FB`) SaaS design system with reusable `StatCard`, `SectionCard`, `EmptyState`, and skeleton components.
  - Added 5 local photorealistic editorial images in `frontend/public/images/` (`hero-response.jpg`, `volunteer-coordination.jpg`, `first-aid-care.jpg`, `blood-support.jpg`, `transport-assist.jpg`).
  - Redesigned Landing Page, Login/Register split-screen auth, collapsible sidebar + top notification/profile dropdowns in `Layout.jsx`, custom Leaflet SVG markers & floating legend/recenter controls in `MapPicker.jsx`, Citizen/Volunteer/Admin dashboards, and dedicated `/heatmap` route (`HeatmapPage.jsx`).
  - Fixed OpenStreetMap tiles (`tile.openstreetmap.org`), `NavLink` exact match on `/emergencies`, collapsed sidebar spacing, header wrapping, and PieChart legend formatting; re-verified in live browser with zero console errors, zero 4xx/5xx API calls, and zero broken images.
- **Frontend Production Build (`npm run build`)**: PASSED (`2211 modules transformed`, built `dist/` cleanly).
- **Render Deployment Preparation**: READY
  - Added PostgreSQL JDBC driver (`pom.xml`), `application-prod.yml`, portable `TEXT` column definition in `Emergency.java`, wildcard CORS/WebSocket origin support, `backend/Dockerfile` (`eclipse-temurin:21-jre-alpine`), `backend/.dockerignore`, frontend `VITE_BACKEND_HOST` / `VITE_API_BASE_URL` / `VITE_WS_URL` resolution, and `render.yaml` Blueprint (`rescue-bridge-db`, `rescue-bridge-api`, `rescue-bridge-web`).
  - Live Render deployment requires pushing the repository to GitHub and connecting it in the Render Dashboard (no GitHub remote or Render CLI/token is configured locally).

## Commands to Run the Application
1. **Backend**:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.2"
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "<your_mysql_password>"
   cd C:\Users\manch\.gemini\antigravity\scratch\lifesync\backend
   java -jar target\lifesync-backend-1.0.0.jar
   ```
   *(Or run via Maven using the cached Maven binary in `~/.m2/wrapper/dists/.../mvn.cmd spring-boot:run`)*
2. **Frontend**:
   ```powershell
   cd C:\Users\manch\.gemini\antigravity\scratch\lifesync\frontend
   npm run dev
   ```
3. **Run Tests**:
   ```powershell
   & "C:\Users\manch\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd" -f backend\pom.xml test -o
   ```
