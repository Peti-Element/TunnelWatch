# TunnelWatch

Monitoring for CAN gateways on machines in Alpine railway tunnels.

A SICK TDC-E gateway running the CAN App reads the machine's CAN bus, decodes the messages into named
signals following the J1939 profile (engine speed, coolant temperature, oil pressure, fuel level) and
publishes them over MQTT, REST and WebSocket. TunnelWatch is the window into that data: an Android app
for the operator in the field, a web application for the site manager, and a backend that stores the
history and raises alarms.

Student project for the course *Analiza i razvoj programa* at FOI, built under the WBL model with
SICK Mobilisis.

## Repository map

| Path | What it is |
|---|---|
| [`Software/Android`](Software/Android) | Android application, Kotlin and Jetpack Compose — the main deliverable |
| [`Software/Backend`](Software/Backend) | ASP.NET Core Web API (.NET 10), MQTT ingestion, PostgreSQL |
| [`Software/Web`](Software/Web) | web application for the site manager, React and TypeScript |
| [`Software/Tools/tdce-simulator`](Software/Tools/tdce-simulator) | device simulator, so everything runs without real hardware |
| [`Documentation`](Documentation) | where the project documentation lives |

Every folder above has its own README with requirements, how to run it and how it is structured.

## Getting started

The full step-by-step setup for all parts — tools, secrets, emulator, and a checklist to verify that
everything works — is on Confluence:

**[Development environment setup guide](https://peti-element.atlassian.net/wiki/spaces/PELEMENT/pages/15761409/Development+environment+setup+guide)**

The short version, once Docker Desktop and the .NET 10 SDK are installed. In `Software/Backend`:

```bash
docker compose up -d
dotnet user-secrets set "Jwt:Key" "<random string of at least 32 characters>" --project src/TunnelWatch.Api
dotnet user-secrets set "Seed:AdminPassword" "<password of your choice>" --project src/TunnelWatch.Api
dotnet run --project src/TunnelWatch.Api
```

`docker compose` starts the MQTT broker and PostgreSQL. The API then listens on
<http://localhost:5161>, with Swagger at `/swagger`.

Two things worth knowing before anything else:

- **Every endpoint except login and `/health` needs a token.** On first run the API creates the user
  `admin` with the password from `Seed:AdminPassword`. Log in through `POST /api/auth/login`, then use
  **Authorize** in Swagger. The same account logs you into the Android and web applications.
- **No gateway is required.** Run the [simulator](Software/Tools/tdce-simulator) and the machine shows
  up as `tdce-sim`, with signal values changing every second.

## Tests

```bash
cd Software/Backend  && dotnet test                   # 189 tests
cd Software/Android  && ./gradlew testDebugUnitTest   # 177 tests
```

Neither suite needs a database, a gateway or an Android device.

## Architecture

The backend follows Clean Architecture (`Domain` → `Application` → `Infrastructure` → `Api`). The
Android application is split into five Gradle modules, with interfaces in `:core` and implementations
in the module that owns the technology, so screens depend on an interface rather than on Retrofit or
Room.

Context, container and component diagrams plus the ER model are on the
[Arhitektura](https://peti-element.atlassian.net/wiki/spaces/PELEMENT/pages/15892488/Arhitektura)
page.

## Project management

| | |
|---|---|
| Tasks | [Jira — project PELEMENT](https://peti-element.atlassian.net/jira/software/projects/PELEMENT/boards/1) |
| Documentation | [Confluence — space PELEMENT](https://peti-element.atlassian.net/wiki/spaces/PELEMENT/overview) |

### Working with the repository

- `develop` is the integration branch and the default branch; all work lands there.
- `main` is reserved for released state. Nothing has been released yet, so it is still at the initial
  commit.
- One branch per Jira issue, branched from `develop`: `feature/PELEMENT-<number>-<short-description>`.
- Commit messages start with the issue key: `PELEMENT-<number> <description in English>`.
- Changes reach `develop` through a pull request with a code review.

The full working agreement, the Definition of Ready and the Definition of Done are on Confluence.

## Team

Peti element — Filip Grgac, Nikola Bilić, Leon Lipovac, Tin Račić.
Mentor: Lovro Posarić. Company mentors at SICK Mobilisis: Mišo Džeko, Karlo Međimorec, Elena Kržina.
