# Frontend Verification Report (`frontend/awe-web`)

**Date:** 2026-12-26  
**Stack:** React 18, TypeScript, Vite 6, Tailwind CSS, React Router, TanStack Query, Axios, Lucide React

## Build Status

- `npm install`: **Passed** (182 packages)
- `npm run build` (`tsc -b && vite build`): **Passed** (**0 errors**, `dist/` generated)

## Screen-by-Screen Status

| Screen | Backend API Endpoint | Status |
|---|---|---|
| Login | `POST /api/v1/auth/dev-token` | Implemented & Build verified |
| Admin / Employee Dashboard | `GET /api/v1/dashboards/{admin,employee}` | Implemented & Build verified (zero hardcoded stats) |
| Company Management (`/tenants`) | `GET /api/v1/tenants/current` | Implemented & Build verified |
| Users & Role Mapping (`/users`) | `GET/POST /api/v1/users` | Implemented & Build verified |
| Role Definitions (`/roles`) | `GET/POST /api/v1/roles` | Implemented & Build verified |
| Company Modules (`/modules`) | `GET/POST /api/v1/modules` | Implemented & Build verified |
| Activity Definitions (`/activities`) | `GET/POST /api/v1/activities` | Implemented & Build verified |
| Workflow Designer & Publishing (`/workflow-designer`) | `GET /api/v1/workflows`, `PUT .../steps`, `POST .../publish` | Implemented & Build verified |
| Workflow Runs (`/workflows`, `/assignments`, `/reviews`) | `GET /api/v1/workflow-instances` | Implemented & Build verified |
| My Activities & Timers (`/my-activities`, `/timers`) | `GET /api/v1/activity-instances/mine`, `/start`, `/reviews`, `/blockers`, `/confirm-completion`, `/timers/*` | Implemented & Build verified |
| Escalation Monitoring (`/escalations`) | `GET /api/v1/escalations/logs`, `POST .../respond` | Implemented & Build verified |
| Notification Center (`/notifications`) | `GET /api/v1/notifications/inbox`, `POST .../read` | Implemented & Build verified |
| Audit Reports (`/audit`) | `GET /api/v1/audit-logs` | Implemented & Build verified |

## Pending Runtime UI Items

- Live browser click-through verification against running API/PostgreSQL was not performed in this terminal session.
- Dedicated file upload UI for `awe_activity_attachments` and SignalR live toast subscription are not yet wired in the frontend components.
