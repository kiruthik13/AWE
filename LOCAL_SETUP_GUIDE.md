# AWE Local Windows Setup Guide (No Docker Required)

## 1. Local PostgreSQL Instance Detection Summary

| Instance | Type | Port | Status |
|---|---|---|---|
| `postgresql-x64-18` (Windows Service, Automatic) | **Permanent** | **`5432`** | **Running** (`127.0.0.1:5432 - accepting connections`) |
| `pg_awe_dev` (scratch verification folder) | Temporary | `5433` | Stopped (used only for automated schema/RLS verification) |

Use the **permanent** `postgresql-x64-18` server on **`127.0.0.1:5432`** for ongoing development.

---

## 2. pgAdmin 4 Server Registration Details

Open pgAdmin 4 (`C:\Program Files\PostgreSQL\18\pgAdmin 4\runtime\pgAdmin4.exe`) and register:

- **Name:** `AWE Local PostgreSQL 18`
- **Host name/address:** `127.0.0.1`
- **Port:** `5432`
- **Maintenance database:** `postgres`
- **Username:** `postgres` (for admin/schema setup) or `awe_app` (for app-level RLS verification)
- **Password:** *(enter your local PostgreSQL password — never store passwords in git)*

---

## 3. One-Time Database Initialization (via pgAdmin 4 Query Tool or `psql`)

> Only run if `awe_dev` does **not** already contain the 23 `awe_*` tables.

1. Create database: `CREATE DATABASE awe_dev;`
2. Run in exact order against `awe_dev`:
   - `database/schema/AWE-V3.1.sql`
   - `database/schema/AWE-RLS.sql`
   - `database/seeds/AWE-Dev-Seed.sql`
3. Create non-superuser app role (`FORCE RLS` enforced):
   ```sql
   CREATE ROLE awe_app LOGIN PASSWORD '<STRONG_PASSWORD>' NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS;
   GRANT USAGE ON SCHEMA public TO awe_app;
   GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO awe_app;
   GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO awe_app;
   ```

---

## 4. Configure Credentials via .NET User Secrets (No Hardcoded Passwords)

Run once from both `backend/src/AWE.API` and `backend/src/AWE.Worker`:

```powershell
# AWE.API
cd C:\Users\Kathik\.gemini\antigravity\scratch\AWE\backend\src\AWE.API
dotnet user-secrets init
dotnet user-secrets set "ConnectionStrings:AweDatabase" "Host=127.0.0.1;Port=5432;Database=awe_dev;Username=awe_app;Password=<YOUR_PASSWORD>"
dotnet user-secrets set "Authentication:JwtSigningKey" "<MIN_32_CHAR_DEV_SECRET_KEY>"

# AWE.Worker
cd C:\Users\Kathik\.gemini\antigravity\scratch\AWE\backend\src\AWE.Worker
dotnet user-secrets init
dotnet user-secrets set "ConnectionStrings:AweDatabase" "Host=127.0.0.1;Port=5432;Database=awe_dev;Username=awe_app;Password=<YOUR_PASSWORD>"
```

---

## 5. Start & Stop AWE Locally (Without Docker)

```powershell
cd C:\Users\Kathik\.gemini\antigravity\scratch\AWE
.\start-awe.ps1
```

Stop only the AWE processes (leaves PostgreSQL running):

```powershell
.\stop-awe.ps1
```

### Manual Startup Commands

```powershell
# Terminal 1 — Backend API
cd backend\src\AWE.API
dotnet run --no-launch-profile

# Terminal 2 — Background Worker
cd backend\src\AWE.Worker
dotnet run --no-launch-profile

# Terminal 3 — React Frontend
cd frontend
npm run dev
```

---

## 6. URLs & Development Login

- **Frontend:** `http://localhost:5173`
- **API Base:** `http://localhost:5000/api/v1`
- **Swagger:** `http://localhost:5000/swagger`
- **Health Check:** `http://localhost:5000/health`
- **SignalR Hub:** `http://localhost:5000/hubs/notifications`

**Development Login** (after running `AWE-Dev-Seed.sql`, restricted to `ASPNETCORE_ENVIRONMENT=Development`):
- Tenant Code: `ACME`
- Subject Refs: `admin-01` (Admin), `emp-01` (Employee), `emp-02` (Employee), `lead-01` (Team Lead), `mgr-01` (Manager)

---

## 7. Standalone SMTP Testing (Mailpit — No Docker)

Download `mailpit.exe` for Windows and run:
```powershell
mailpit.exe --smtp 127.0.0.1:1025 --listen 127.0.0.1:8025
```
`AWE.Worker` is preconfigured for `Smtp:Host = 127.0.0.1` and `Smtp:Port = 1025`. View captured test emails at `http://localhost:8025`.

---

## 8. Troubleshooting

- **Port `5432` not reachable:** Check Windows service `postgresql-x64-18` is `Running`.
- **PostgreSQL password prompt / auth error:** Ensure `.NET User Secrets` matches the `awe_app` password set in pgAdmin 4.
- **`428C9` or `23514` errors:** Already fixed in `IdentityConfigurations.cs`, `WorkflowDesignService.cs`, and `AWE-Dev-Seed.sql`.
- **Docker files:** `docker-compose.yml` and `deployment/docker/` remain optional for deployment and are not used for local development.
