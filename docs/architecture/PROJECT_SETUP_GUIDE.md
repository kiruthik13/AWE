# AWE Project Setup Guide

## Prerequisites

- **.NET SDK 10.0+**
- **Node.js 22+ & npm**
- **PostgreSQL 16/18** (with `btree_gist` extension) — *or* Docker Desktop

## Option A — Local PostgreSQL Setup (No Docker)

1. Create database `awe_dev` and run scripts **in order**:
   ```bash
   psql -h 127.0.0.1 -p 5432 -U postgres -d awe_dev -v ON_ERROR_STOP=1 -f database/schema/AWE-V3.1.sql
   psql -h 127.0.0.1 -p 5432 -U postgres -d awe_dev -v ON_ERROR_STOP=1 -f database/schema/AWE-RLS.sql
   psql -h 127.0.0.1 -p 5432 -U postgres -d awe_dev -v ON_ERROR_STOP=1 -f database/seeds/AWE-Dev-Seed.sql
   ```
2. Create a non-superuser application role (enforces PostgreSQL `FORCE ROW LEVEL SECURITY`):
   ```sql
   CREATE ROLE awe_app LOGIN PASSWORD 'CHANGE_ME' NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS;
   GRANT USAGE ON SCHEMA public TO awe_app;
   GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO awe_app;
   GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO awe_app;
   ```
3. Run the API:
   ```bash
   cd backend/src/AWE.API
   dotnet run
   ```
4. Run the Worker:
   ```bash
   cd backend/src/AWE.Worker
   dotnet run
   ```
5. Run the Frontend:
   ```bash
   cd frontend/awe-web
   npm install
   npm run dev
   ```
6. Run the sample Invoice integration client:
   ```bash
   cd integrations/dotnet-client
   set AWE_BASE_URL=http://localhost:5000/api/v1
   set AWE_TOKEN=<jwt-from-/api/v1/auth/dev-token>
   dotnet run
   ```

## Option B — Docker Compose

```bash
cp .env.example .env
# Edit .env with strong passwords / JWT secret
docker compose up --build
```
Docker automatically runs `AWE-V3.1.sql` and `AWE-RLS.sql` once on first volume initialization. Do not re-run them manually unless resetting the volume.
