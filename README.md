# HelpHub — Community Service Portal

HelpHub is a React/Vite and Spring Boot portal for coordinating assistance, donations,
volunteer work and NGO programs. It includes a public landing page, sign-in and
registration, five account workspaces, permission-scoped APIs, and persistent storage.

## Requirements

- Java JDK 17 or newer, Maven 3.9+
- Node.js 22.12+ and npm
- No external database is required for local development. H2 uses a local file.
- MySQL remains supported for existing installations.

## Start locally

Open two terminals in the extracted project folder.

**Terminal 1 — Spring Boot backend**

```powershell
cd backend
mvn spring-boot:run
```

**Terminal 2 — React frontend**

```powershell
cd frontend
npm ci
npm run dev
```

Open **http://localhost:5173**. Create a community member, donor, volunteer or NGO
account using the registration page. The backend runs on port 8080. Vite proxies
`/api` requests to it. You can confirm the backend is running at
`http://localhost:8080/api/health`.

By default, the H2 database is saved in `backend/data/` and survives restarts.
The database, build outputs, credentials and dependencies are not included in the ZIP.

## Administrator account

Administrator registration is deliberately disabled. To provision an administrator,
stop the backend, set an email and a password in the backend terminal, then start
it again. Pick your own strong password (at least 8 characters, at most 72 UTF-8 bytes).

PowerShell:

```powershell
$env:HELPHUB_ADMIN_EMAIL = "admin@example.test"
$env:HELPHUB_ADMIN_PASSWORD = "replace-with-your-own-strong-password"
$env:HELPHUB_ADMIN_NAME = "Portal Administrator"
mvn spring-boot:run
```

Sign in with these credentials. Existing administrators are not overwritten;
a non-admin account with the chosen email is never elevated automatically.
Do not commit or share your password.

## Reuse an existing MySQL database

Set these environment variables in the backend terminal before starting it.
Use your existing database URL, credentials and database name:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/helphub?serverTimezone=UTC"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-database-password"
mvn spring-boot:run
```

Keep your existing database backed up. The application uses Hibernate's schema
update mode. Switching back to the default H2 configuration will use a separate
local database and does not migrate MySQL data.

For a deployment, set `HELPHUB_JWT_SECRET` to a strong, private value of at least
32 UTF-8 bytes. Without one, local sessions expire when the backend restarts.
Set `HELPHUB_CORS_ORIGINS` to your permitted frontend origins if hosting the
frontend separately, and configure `VITE_API_URL` with the actual API URL before
building the frontend. Otherwise serve `/api` through your reverse proxy.

## Workspaces

| Role | Functions |
| --- | --- |
| Community member | Raise, search, edit or cancel eligible requests; follow request status |
| Donor | Record donations, withdraw pending donations, CSV history, recurring donation schedules, campaign contributions and item pickups |
| Volunteer | Find available work, accept, start and complete tasks; view service hours, download certificate and history |
| NGO | Review requests, approve and manage donations, manage pickups, create programs and campaigns, assign volunteers, receive notifications and view reports |
| Administrator | Monitor request status, donation records and tasks, create volunteer opportunities and export aggregate activity reports |

All dashboards include personal account settings and role-specific data. Donations
are **records of pledges and receipts**, not payment transactions; no funds are
charged. Real public deployment requires verified organizations, abuse prevention,
email verification, password recovery, production database migrations and monitoring.

## Verify changes

Backend:

```bash
cd backend
mvn test
sh check-domain.sh
```

On Windows, `check-domain.sh` can be run using Git Bash. Maven also runs the backend
test suite, including the isolated database and controller workflow integration test.

Frontend:

```bash
cd frontend
npm ci
npm test
npm run build
npm run preview
```

The production build is written to `frontend/dist/`. The included GitHub Actions
workflow runs backend tests, frontend tests and the frontend build.


## Insights and reporting

The **Insights** dashboard includes 64 role-aware reports, date filters, comparison charts and aggregate CSV exports. See [Insights update](docs/INSIGHTS_UPDATE.md) for usage and calculation details.
