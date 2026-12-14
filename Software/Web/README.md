# TunnelWatch Web

Web application for the site manager: a list of machines and the latest values of their signals. Built with React, TypeScript and Vite; data comes from the TunnelWatch backend (`GET /api/gateways`, `GET /api/gateways/{id}/latest`), which requires a logged-in user.

## Requirements

- Node.js (LTS) with npm
- Running backend for live data (see `Software/Backend/README.md`)

### Windows PowerShell

By default PowerShell blocks scripts, so `npm` fails with "running scripts is disabled on this system". Either:

- allow local scripts once for your user (recommended):

  ```powershell
  Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser
  ```

- or use `npm.cmd` (and `npx.cmd`) instead of `npm` in every command:

  ```powershell
  npm.cmd install
  npm.cmd run dev
  ```

In Command Prompt (`cmd`) `npm` works without any change.

## Run

In `Software/Web`:

```bash
npm install
npm run dev
```

Open http://localhost:5173.

Requests to `/api` are forwarded by the Vite dev server to the local backend at http://localhost:5161 (see `vite.config.ts`), so the backend needs no CORS settings. Start the backend first:

```bash
cd ../Backend
docker compose up -d
dotnet run --project src/TunnelWatch.Api
```

## Login and session

The application opens on the login page. Log in as `admin` with the password set in
`Seed:AdminPassword` when the backend was configured.

- The token is kept in `sessionStorage`, so closing the tab logs you out.
- When the token expires the backend answers 401 and the application returns to the login page with
  the message "Sesija je istekla".
- **Odjava** is in the header.

## Routes

| Route | Page |
|---|---|
| `/login` | login |
| `/` | redirects to `/machines` |
| `/machines` | list of machines |
| `/machines/:id` | latest signal values of one machine |
| anything else | not found |

Every route except `/login` is behind `RequireAuth` and redirects to the login page without a token.

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | development server with hot reload |
| `npm run build` | type check and production build into `dist/` |
| `npm run lint` | lint with Oxlint |
| `npm run preview` | serve the production build locally |

## Structure

| Path | Content |
|---|---|
| `src/main.tsx` | entry point, router, `AuthProvider` |
| `src/App.tsx` | routes and route protection (`RequireAuth`) |
| `src/pages/` | one component per route |
| `src/components/` | shared components: layout, state messages, status badge |
| `src/api/` | calls to the backend: login in `auth.ts`, machines and signals in `gateways.ts` |
| `src/auth/` | token storage and login state (`AuthProvider`) |
| `src/hooks/` | periodic refresh of the displayed data |
| `vite.config.ts` | Vite config, `/api` proxy |