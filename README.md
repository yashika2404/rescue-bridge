# Rescue Bridge — Intelligent Community Assistance & Emergency Response Coordination Platform

> **Emergency Disclaimer:** Rescue Bridge is a community assistance and volunteer coordination platform. It is **NOT** a substitute for professional emergency services (ambulance, police, or fire dispatch). In life-threatening situations, always contact official emergency services (**112 / 911**) immediately.

---

## 1. Project Overview

**Rescue Bridge** connects citizens in urgent need with verified nearby volunteers, eligible blood donors, and community transport drivers. It reduces response delays using a **weighted, explainable volunteer matching engine**, **pessimistic-locked automatic reassignment** on rejection or timeout, **real-time WebSocket notifications**, and **OpenStreetMap geolocation tracking**.

---

## 2. Core Features

- **Role-Based Access Control (RBAC)**:
  - **Citizen**: Report emergencies with GPS/map pin, track live status timelines, inspect matching rationale, find nearby blood donors, request community transport, submit feedback.
  - **Volunteer**: Register with skills, certifications, vehicle info, and service radius; admin verification workflow; live availability toggle (`AVAILABLE_NOW`, `ON_CALL`, `BUSY`, `OFFLINE`); accept/decline assignments; update task progress; view reliability score.
  - **Administrator**: Real-time database KPIs, Recharts analytics, geospatial emergency heatmap, volunteer verification queue, user account suspension/reactivation, category governance, manual rematching, and audit logs.
- **Intelligent Volunteer Matching Engine (`40% / 30% / 20% / 10%`)**:
  - Filters verified, active, available volunteers within their service radius and concurrent workload cap (`max-active-assignments`), excluding previously attempted responders.
  - Computes weighted score: **Skill Compatibility (40%)**, **Geographical Proximity via Haversine (30%)**, **Availability & Workload (20%)**, and **Historical Reliability (10%)**.
  - Stores full score breakdowns and human-readable selection explanations in `assignments` and `assignment_history`.
- **Automatic Reassignment System**:
  - Triggered immediately when a volunteer rejects an assignment OR via Spring `@Scheduled` timeout monitoring (`lifesync.matching.assignment-timeout-seconds`).
  - Uses pessimistic database locking (`PESSIMISTIC_WRITE`) to prevent concurrent double-assignments.
- **Duplicate-Report Detection**:
  - Flags potential duplicate emergencies reported in the same category within configurable spatial (`250m`) and temporal (`30 min`) thresholds.
- **Blood Donor Discovery & Consent Privacy**:
  - Supports all 8 blood groups (`A+`, `A-`, `B+`, `B-`, `AB+`, `AB-`, `O+`, `O-`), configurable minimum donation interval checks (`90 days`), mandatory medical disclaimer, and consent-gated contact disclosure (phone/email hidden until donor accepts a request).
- **Emergency Community Transport**:
  - Pickup/destination Leaflet map selection, route polyline, Haversine distance estimate, nearby driver matching, and explicit EMS distinction disclaimer.
- **Real-Time Notifications + Optional Integrations**:
  - STOMP over WebSocket (`/ws`) with automatic 20-second DB polling fallback.
  - Optional **Google Gemini API** integration (`GEMINI_API_KEY`) with deterministic rule-based fallback when unconfigured.
  - Optional **Firebase Cloud Messaging** (`FIREBASE_ENABLED`, `FIREBASE_SERVER_KEY`) push delivery.

---

## 3. Architecture & Technology Stack

```
┌───────────────────────────┐       HTTP + JWT / STOMP WS       ┌──────────────────────────────────┐
│   React + Vite Frontend   │ ◄───────────────────────────────► │    Spring Boot 3.4 (Java 21)     │
│  Tailwind CSS • Leaflet   │                                   │  Spring Security • JPA • STOMP   │
│  Recharts • Axios • Lucide│                                   │  Matching Engine • Scheduler     │
└───────────────────────────┘                                   └────────────────┬─────────────────┘
                                                                                 │ JDBC / Hibernate
                                                                                 ▼
                                                                ┌──────────────────────────────────┐
                                                                │            MySQL 8.0             │
                                                                │  16 Normalized Relational Tables │
                                                                └──────────────────────────────────┘
```

- **Backend**: Java 21 target, Spring Boot 3.4.1 (Web, Data JPA, Security, Validation, WebSocket, Actuator), JJWT 0.12.6, BCrypt, Springdoc OpenAPI UI (`/swagger-ui.html`), MySQL Connector/J, H2 (test scope), JUnit 5 + Mockito.
- **Frontend**: React 18, Vite 6, Tailwind CSS 3, React Router 6, Axios, Recharts, Lucide React, Leaflet + React-Leaflet (OpenStreetMap), `@stomp/stompjs` + `sockjs-client`.
- **Database**: MySQL 8.0 with normalized tables, foreign keys, unique constraints, and composite indexes (`database/schema.sql`, `database/seed.sql`).

---

## 4. Environment Variables

Copy `.env.example` to `.env` and set your local values:

| Variable | Default | Purpose |
|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `lifesync_db` | MySQL connection target |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / *(required)* | MySQL credentials |
| `JWT_SECRET` | Dev fallback | 32+ char signing secret for JWT |
| `JWT_EXPIRATION_MS` | `86400000` | Token validity (24 hours) |
| `MATCHING_WEIGHT_*` | `0.40 / 0.30 / 0.20 / 0.10` | Skill, Proximity, Availability, Reliability weights |
| `ASSIGNMENT_TIMEOUT_SECONDS` | `120` | Automatic reassignment timeout |
| `DUPLICATE_RADIUS_METERS` / `WINDOW_MINUTES` | `250` / `30` | Duplicate detection thresholds |
| `BLOOD_DONATION_MIN_INTERVAL_DAYS` | `90` | Blood donor cooldown check |
| `GEMINI_API_KEY` | *(optional)* | Enables Gemini generative summaries (rule-based fallback works if blank) |
| `FIREBASE_ENABLED` / `FIREBASE_SERVER_KEY` | `false` / *(optional)* | Enables FCM push notifications (WebSocket + DB polling always active) |

---

## 5. Setup & Execution Instructions

### A. Database Setup (MySQL 8.0)
Ensure MySQL 8.0 is running on port `3306`. You can either initialize tables via script or let Spring Boot JPA (`ddl-auto: update` + `createDatabaseIfNotExist=true`) create them automatically:
```sql
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
```

### B. Backend Setup (Spring Boot)
```powershell
cd backend
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```
Or run the packaged JAR:
```powershell
java -jar backend/target/lifesync-backend-1.0.0.jar
```
- Backend API: `http://localhost:8080/api`
- Swagger / OpenAPI Docs: `http://localhost:8080/swagger-ui.html`

### C. Frontend Setup (React + Vite)
```powershell
cd frontend
npm install
npm run dev
```
- Frontend App: `http://localhost:5173` (proxied to `localhost:8080` for `/api` and `/ws`).
- Production Build: `npm run build` (outputs to `frontend/dist`).

### D. Render Cloud Deployment (Blueprint)
This repository includes a production-ready `render.yaml` Blueprint and `backend/Dockerfile` for Render:
1. Push this repository to a GitHub repository (`.env` is gitignored).
2. In the [Render Dashboard](https://dashboard.render.com), select **New + → Blueprint** and connect your GitHub repository.
3. Render automatically provisions:
   - `rescue-bridge-db` (Managed PostgreSQL database)
   - `rescue-bridge-api` (Spring Boot Docker web service running `--spring.profiles.active=prod`)
   - `rescue-bridge-web` (React/Vite static site with SPA rewrite `/* -> /index.html`)
4. Optional secrets (`GEMINI_API_KEY`, `FIREBASE_ENABLED`, `FIREBASE_SERVER_KEY`) can be set in Render's **Environment** tab for `rescue-bridge-api`.

---

## 6. Seeded Demo Accounts

When `SEED_DEMO_ACCOUNTS=true` (default), `DataInitializer` creates these BCrypt-hashed evaluation accounts (without inventing fake emergency history):

| Role | Email | Password | Notes |
|---|---|---|---|
| **Admin** | `admin@rescuebridge.org` | `Admin@1234` | Full governance, verification, analytics |
| **Citizen** | `citizen@rescuebridge.org` | `Citizen@1234` | Report emergencies, search blood/transport |
| **Volunteer (Verified)** | `volunteer1@rescuebridge.org` | `Volunteer@1234` | Paramedic, First Aid, Trauma, SUV |
| **Volunteer (Verified)** | `volunteer2@rescuebridge.org` | `Volunteer@1234` | Driver, Rescue, Blood Donor (`O+`) |
| **Volunteer (Pending)** | `volunteer.pending@rescuebridge.org` | `Volunteer@1234` | Awaiting Admin verification |

---

## 7. Key API Endpoints

| Method & Path | Role | Description |
|---|---|---|
| `POST /api/auth/register` | Public | Register Citizen or Volunteer |
| `POST /api/auth/login` | Public | Authenticate and receive JWT |
| `GET /api/categories` / `GET /api/skills` | Public | List emergency categories and skills |
| `POST /api/emergencies` | Authenticated | Report emergency + trigger matching engine |
| `GET /api/emergencies/duplicates-check` | Authenticated | Check nearby recent duplicate reports |
| `GET /api/emergencies/my` / `GET /api/emergencies/{id}` | Authenticated | Track requests, match breakdown, and logs |
| `GET /api/volunteers/me` / `PUT /api/volunteers/me/availability` | Volunteer | Manage profile, radius, skills, availability |
| `GET /api/assignments/me` | Volunteer | View incoming/active/past assignments |
| `POST /api/assignments/{id}/accept` / `reject` | Volunteer | Accept or reject (triggers reassignment) |
| `PATCH /api/assignments/{id}/status` | Volunteer | Update `IN_PROGRESS` / `COMPLETED` |
| `POST /api/blood-donors/profile` / `GET /api/blood-donors/search` | Authenticated | Register donor / search nearby donors |
| `POST /api/blood-donors/requests` / `PATCH .../respond` | Authenticated | Coordinate blood requests & consent |
| `POST /api/transport/requests` / `GET /api/transport/drivers` | Authenticated | Community transport requests & drivers |
| `GET /api/notifications` / `PATCH /api/notifications/read-all` | Authenticated | Notification centre |
| `POST /api/feedback` | Citizen | Rate resolved response & update reliability |
| `GET /api/admin/analytics` / `GET /api/admin/volunteers` / `PATCH .../verify` | Admin | Platform analytics, heatmap, governance |
| `PATCH /api/admin/users/{id}/status` / `GET /api/admin/audit-logs` | Admin | Account suspension & audit trails |

---

## 8. Testing

Run the automated backend unit & integration test suite (JUnit 5 + Mockito + Spring Boot MockMvc with H2 in MySQL compatibility mode):
```powershell
cd backend
mvn test
```
Tests verify:
- Weighted matching algorithm scoring & exclusions (`VolunteerMatchingServiceTest`)
- Registration, duplicate email 409 conflict, BCrypt login, JWT RBAC (`LifeSyncIntegrationTest`)
- Emergency reporting -> automatic matching -> volunteer rejection -> automatic reassignment -> timeout reassignment -> completion -> feedback -> blood donor interval & transport dispatch -> real analytics aggregates.

---

## 9. Screenshots

*(Add screenshots of the Landing Page, Citizen Dashboard, Emergency Reporting & Matching Explanation, Volunteer Hub, Blood Donor Discovery, and Admin Analytics Heatmap after running the full stack locally.)*
