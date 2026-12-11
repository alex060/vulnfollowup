# VulnFollowUp

[![Project](https://img.shields.io/badge/Project-Intermodular%202º%20DAM-blue.svg)](#)
[![Regulation](https://img.shields.io/badge/Compliance-EU%20DORA%202022%2F2554-green.svg)](#)
[![CVSS](https://img.shields.io/badge/Standard-CVSS%20v3.1-orange.svg)](#)

> **VulnFollowUp** is an internal, defensive platform for tracking, evaluating, and prioritizing technological vulnerabilities and ICT third-party provider risks. Developed as part of the 2nd Year Higher Technical Certificate in Multiplatform Application Development (CFGS DAM) at Nebrija FP.

---

## 1. Project Overview & Context

In compliance with **Regulation (EU) 2022/2554 (DORA)** on digital operational resilience for the financial sector, financial entities and their ICT service providers must demonstrate strict control over technological risks, critical asset mapping, third-party dependencies, and vulnerability remediation workflows.

**VulnFollowUp** provides:
- Centralized tracking of technical assets and ICT providers.
- Standardized vulnerability evaluation using **CVSS Base v3.1** metrics (validated server-side: vector, score and severity must match).
- End-to-end remediation lifecycle: `ABIERTA` $\rightarrow$ `PENDIENTE DE REMEDIACIÓN` $\rightarrow$ `RESUELTA` $\rightarrow$ `CERRADA`.
- Provider risk assessments and critical vulnerability reports.
- Real-time client dashboard and cross-platform access (Desktop/Web & Android Mobile App).

> **Responsible Use Notice**: VulnFollowUp is strictly a defensive management and auditing tool. It does not perform active network scanning, vulnerability exploitation, or penetration testing. All records utilize synthetic or publicly available CVE data.

---

## 2. System Architecture

The solution follows a multi-tier, client-server architecture powered by a unified REST API:

```
┌─────────────────────────┐
│       Android App       │ (PMDM - Mobile Tracking & Offline Cache)
└───────────┬─────────────┘
            │  HTTPS/JSON
┌───────────┴─────────────┐
│ Desktop / SPA Web App   │ (DI - Admin & Analyst Management Dashboard)
└───────────┬─────────────┘
            │  HTTPS/JSON
            ▼
┌─────────────────────────┐
│     VulnFollowUp API    │ (PSP + AD + SGE - Business Logic, Auth, Concurrency, DORA)
│    (Spring Boot / Java) │
└───────┬─────────┬───────┘
        │         │ ProcessBuilder
        │         ▼
        │   ┌─────────────────────────┐
        │   │ Child Reporting Process │ (External automated reports / maintenance)
        │   └─────────────────────────┘
        │ JPA / JDBC
        ▼
┌─────────────────────────┐
│   Relational Database   │ (PostgreSQL; H2 only for automated tests)
└─────────────────────────┘
```

---

## 3. Repository Structure

```text
vulnfollowup/
├── backend/            # REST API service, concurrency & ICT provider logic (PSP + AD + SGE)
│   ├── scripts/        # generate-cert.sh / generate-cert.ps1 (local HTTPS certificate)
│   └── tests/          # Postman collection + environment (Newman compatible)
├── desktop-client/     # Desktop / SPA Web client (DI)
├── android-app/        # Mobile application (PMDM)
├── database/           # Relational schema DDL, initial seed scripts & queries
├── data/               # Initial JSON/CSV datasets (assets, vulnerabilities, providers)
├── docs/
│   ├── api/            # REST API contract
│   ├── casos_de_uso.md # Use-case specification + sequence/activity diagrams
│   ├── ui/             # Mobile wireframes (static export of the Figma design)
│   ├── english/        # Technical bilingual glossary, executive summary & video script
│   ├── ipe/            # Lean Canvas, financial budget, Gantt & meeting minutes
│   ├── sge/            # ICT Provider BPMN workflow diagram & business rules
│   ├── digitalizacion/ # Digital transformation analysis & data flow diagrams
│   └── sostenibilidad/ # Sustainability audit (SDGs), efficiency benchmarks & best practices
├── .env.example        # Template for local configuration (copy to .env, never commit .env)
├── README.md           # Master documentation (EN)
└── .gitignore          # Version control ignore definitions
```

---

## 4. Test Users & Role-Based Access Control (RBAC)

The platform enforces three distinct user profiles:

| Username | Password | Role | Permissions |
| :--- | :--- | :--- | :--- |
| `admin` | `Admin123!` | **ADMIN** | Full system access: user management, ICT provider management, system configuration, all reports. |
| `analyst` | `Analyst123!` | **ANALYST** | Asset registration, vulnerability reporting, CVSS scoring, remediation lifecycle updates, limited mobile updates. |
| `viewer` | `Viewer123!` | **VIEWER** | Read-only access: dashboard inspection, filtered vulnerability review, executive summaries. |

---

## 5. Getting Started & Installation

### Prerequisites
- **Java JDK 21** (`java -version`; `keytool` ships with the JDK)
- **Maven**: not required, the project includes the Maven Wrapper (`mvnw`)
- **PostgreSQL 15+** (tested on 16) with `psql`
- **Node.js 18+** (web client) and **Android Studio** (mobile client)
- **Postman** (or Newman) to run the API tests

### Step 1: Clone the repository
```bash
git clone https://github.com/alex060/vulnfollowup.git
cd vulnfollowup
```

### Step 2: Database setup (PostgreSQL)
```bash
psql -U postgres -c "CREATE DATABASE vulnfollowup_db;"
psql -U postgres -d vulnfollowup_db -v ON_ERROR_STOP=1 -f database/schema.sql
psql -U postgres -d vulnfollowup_db -v ON_ERROR_STOP=1 -f database/seed_data.sql
```
`schema.sql` creates the tables; `seed_data.sql` loads synthetic data (3 users, 4 providers, 8 assets, 8 vulnerabilities).
To start again from scratch, drop and recreate the database and run both scripts again.

### Step 3: Configure credentials (no secrets are stored in the repository)
```bash
cp .env.example .env        # Windows PowerShell: Copy-Item .env.example .env
```
Edit `.env` and set at least `DB_PASSWORD`, `JWT_SECRET` (32+ characters) and `SSL_KEYSTORE_PASSWORD`.
`.env` is git-ignored. The backend reads it automatically from `backend/` or from the repository root.

### Step 4: Create the local SSL certificate (HTTPS)
The API runs over HTTPS with a self-signed certificate that is generated locally and never committed (`backend/certs/` is git-ignored).
```bash
cd backend
./scripts/generate-cert.sh                 # Linux / macOS / Git Bash
# Windows PowerShell:  .\scripts\generate-cert.ps1
```
It uses the password from `SSL_KEYSTORE_PASSWORD` in `.env` and creates `certs/vulnfollowup.p12` (server keystore) and
`certs/vulnfollowup.crt` (public certificate). Equivalent manual command:
```bash
keytool -genkeypair -alias vulnfollowup -keyalg RSA -keysize 2048 -validity 365 -storetype PKCS12 \
  -keystore certs/vulnfollowup.p12 -storepass <password> -keypass <password> \
  -dname "CN=localhost, OU=DAM2, O=VulnFollowUp, C=ES" -ext "SAN=dns:localhost,ip:127.0.0.1"
```

### Step 5: Launch the backend
```bash
cd backend
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```
Check it: <https://localhost:8443/api/health> (the browser warns about the self-signed certificate; accept it).
```bash
curl -k https://localhost:8443/api/health
```

### Step 6: Run the tests
**Unit/integration tests (JUnit, in-memory H2, no PostgreSQL needed):**
```bash
cd backend
./mvnw test                     # Windows: .\mvnw.cmd test
```
**API tests (Postman collection, with the backend running):** see [`backend/tests/README.md`](backend/tests/README.md).
```bash
cd backend
newman run tests/VulnFollowUp.postman_collection.json -e tests/VulnFollowUp.local.postman_environment.json --insecure
```
Sample users are listed in section 4 (`admin`, `analyst`, `viewer`).

### Step 7: Launch the web client
```bash
cd desktop-client
npm install
npm run dev                     # http://localhost:5173 (proxies /api to https://localhost:8443)
```

### Step 8: Android app setup
1. Open `android-app/` in Android Studio and sync Gradle.
2. The current Android login uses `http://10.0.2.2:8080`. The address `10.0.2.2` points from the emulator to your computer.
3. For this local emulator check, open a separate PowerShell terminal in `backend/` and run:

   ```powershell
   $env:SSL_ENABLED = "false"
   $env:SERVER_PORT = "8080"
   .\mvnw.cmd spring-boot:run
   ```

4. Start the app in the emulator and sign in with a sample account. If the emulator cannot reach `10.0.2.2`, follow the [ADB connection steps](android-app/README.md). The main HTTPS instructions above still apply to Postman and the web client.

### Docker

The milestone uses the local setup described above. Docker Compose is pending.

### Try a basic flow by hand (Postman)

1. In Postman, send a `POST` request to `https://localhost:8443/api/auth/login`. Select **Body → raw → JSON** and send:

   ```json
   {
     "username": "analyst",
     "password": "Analyst123!"
   }
   ```

2. Copy the `token` from the response. For the next requests, select **Bearer Token** in the **Authorization** tab and paste it there.
3. Send `GET https://localhost:8443/api/vulnerabilities` to see the sample records. Add `?estado=ABIERTA` to see only open issues.
4. Pick a record and use `PATCH /api/vulnerabilities/{id}/status` to update its status. Use `GET /api/vulnerabilities/{id}/history` to see the change. The [API guide](docs/api/README.md) shows the required fields for each status.
5. To try reports, sign in as `admin` and use the new token. Send `POST /api/reports`, then check the job using the path in the `Location` response header. When the status is `COMPLETED`, download the file with `GET /api/reports/{id}/download` using the job ID.

All short paths in these steps start at `https://localhost:8443` (self-signed certificate: turn off SSL verification in Postman).

---

## 6. Team Members & Contributions

Tasks are split as "leads / reviews / demonstrates" (see `docs/equipo/TABLERO_COMPARTIDO.md`).

- **Alex** ([@alex060](https://github.com/alex060)) - Scope and API contract (T01), login and permissions (T04), CVSS validation (T07), concurrency protection (T10), web forms (T13), Android changes and cache (T16).
- **Adri** ([@adrilop](https://github.com/adrilop)) - Project setup (T02), assets API (T05), JSON import with rollback (T08), async CSV report (T11), web dashboard (T14), distribution (T17).
- **Pablo** - Database and seed data (T03), vulnerabilities API (T06), remediation and audit (T09), providers (T12), Android login and lists (T15), integrated tests (T18).

---

## 7. License & Academic Attribution
Developed for the Intermodular Project at **Instituto Nebrija de Formación Profesional**, Academic Year 2026-2027.

## 8. Project Guide & Shared Team Workflow

The Spanish step-by-step guide explains the requirements, implementation order, checks, and shared learning workflow for **Alex, Adri, and Pablo**:

- [Step-by-step guide (PDF)](Guia_realizacion_VulnFollowUp.pdf)
- [Editable guide (Markdown)](docs/GUIA_REALIZACION_VULNFOLLOWUP.md)
- [Shared task board](docs/equipo/TABLERO_COMPARTIDO.md)
- [Shared knowledge checklist](docs/equipo/CONOCIMIENTO.md)
- [Milestone report (PDF)](docs/memoria/Memoria_DAM2_VulnFollowUp.pdf)

Start by reading sections 1-4 together. Each technical task has a rotating lead, reviewer, and demonstrator. The task board and knowledge checklist start as pending; they describe planned work, not completed implementation.

## 9. UI/UX Design & Prototypes

Wireframes of the main Android screens (login, vulnerability list, filters, detail, status change, providers), their navigation flow and the API endpoint behind each screen: [`docs/ui/README.md`](docs/ui/README.md).

* Figma prototype (public, read-only): https://www.figma.com/design/llNnqtgbAJ59zK6OqMKOdu/VulnFollowUp-wireframes
* Static backup export: [`docs/ui/wireframes_resumen.png`](docs/ui/wireframes_resumen.png) and [`docs/ui/wireframes_moviles.pdf`](docs/ui/wireframes_moviles.pdf)
