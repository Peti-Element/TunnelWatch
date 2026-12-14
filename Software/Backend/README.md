# TunnelWatch Backend

ASP.NET Core Web API (.NET 10) that subscribes to the CAN App MQTT messages from the SICK TDC-E gateway, stores the decoded signals in PostgreSQL, evaluates alarm rules against them and exposes everything over a REST API.

## Requirements

- .NET 10 SDK
- Docker Desktop
- Visual Studio 2026 (18.x)

## Run

In `Software/Backend`:

```bash
docker compose up -d
dotnet user-secrets set "Jwt:Key" "<random string of at least 32 characters>" --project src/TunnelWatch.Api
dotnet user-secrets set "Seed:AdminPassword" "<password of your choice>" --project src/TunnelWatch.Api
dotnet run --project src/TunnelWatch.Api
```

- `docker compose` starts Mosquitto (port 1883) and PostgreSQL 18 (port 5433, user, password and database `tunnelwatch`).
- In Development, database migrations are applied automatically at startup.
- The two secrets are needed once per machine. Without `Jwt:Key` the API does not start, since it has nothing to sign tokens with.
- Swagger UI: http://localhost:5161/swagger
- Request examples: `src/TunnelWatch.Api/TunnelWatch.Api.http`

## Authentication

Every endpoint is closed unless it says otherwise: authorization uses a fallback policy that requires
an authenticated user, so an endpoint is protected even if nobody remembered to mark it. Only
`POST /api/auth/login`, `/health` and the OpenAPI document are anonymous.

On first startup, if `Seed:AdminPassword` is set and the `users` table is empty, the API creates the
user `admin` with that password. Changing the setting later does not change an existing password.

In Swagger, call `POST /api/auth/login`, copy `token` from the response, press **Authorize** and paste
it. A token is valid for `Jwt:ExpiryDays` days.

A route that does not exist answers 401 rather than 404 when called without a token, because
authorization runs before routing. That is deliberate — it keeps an unauthenticated caller from
mapping the API surface by guessing URLs. With a valid token a missing route answers 404 as usual.

## REST API

| Endpoint | Response |
|---|---|
| `POST /api/auth/login` | 200 and a token for correct credentials. 401 with the same message for an unknown user and for a wrong password. Anonymous |
| `GET /api/gateways` | 200, gateways and the time of their last message, sorted by id |
| `GET /api/gateways/{id}/latest` | 200, latest value, unit and timestamp of every signal, sorted by name. 404 "Nema podataka za uređaj" if there is no data |
| `GET /api/rules` | 200, all alarm rules |
| `GET /api/rules/{id}` | 200 or 404 |
| `POST /api/rules` | 201 and the created rule |
| `PUT /api/rules/{id}` | 200 and the updated rule |
| `DELETE /api/rules/{id}` | 204 |
| `GET /api/alarms/active` | 200, active alarms, newest first |
| `GET /health` | 200. Anonymous |

## Configuration

`appsettings.json`:

| Key | Default | Meaning |
|---|---|---|
| `Jwt:Issuer`, `Jwt:Audience` | `TunnelWatch` | must match between issuing and validating a token |
| `Jwt:ExpiryDays` | `7` | how long a token stays valid |
| `Alarms:SimulatedGatewayPrefixes` | `[ "tdce-sim" ]` | gateways whose alarms are flagged as simulated data |

`appsettings.Development.json`:

| Key | Default | Meaning |
|---|---|---|
| `ConnectionStrings:Default` | `Host=localhost;Port=5433;...` | PostgreSQL connection |
| `Mqtt:Host`, `Mqtt:Port` | `localhost`, `1883` | MQTT broker |
| `Mqtt:TopicFilter` | `+/+/+` | Subscription filter, matches `{gateway}/{port}/{profile}` for all gateways |

Secrets never go into `appsettings.json`. They come from user-secrets in development and from
environment variables elsewhere:

| Key | Meaning |
|---|---|
| `Jwt:Key` | secret for the HS256 signature, at least 32 bytes |
| `Seed:AdminPassword` | password for the `admin` user created on first startup |

The backend reconnects to the broker automatically every 5 s if it is unavailable or the connection drops.

## Storage

| Table | Key | Content |
|---|---|---|
| `gateways` | `id` | time of the last received message |
| `latest_signal_values` | `gateway_id`, `signal_name` | value, unit, timestamp. References `gateways` |
| `signal_history` | `gateway_id`, `signal_name`, `minute` | average, minimum, maximum, sample count, unit (one row per signal per minute, UTC). References `gateways` |
| `alarm_rules` | `id` | gateway, signal, operator, threshold, duration, hysteresis, severity, repeat suppression, enabled |
| `alarms` | `id` | the rule that raised it, gateway, signal, value, unit, severity, state, raised and resolved time, whether the data was simulated. References `alarm_rules` |
| `users` | `id` | username (unique index) and password hash |

## Tests

```bash
dotnet test
```

189 tests across three projects. Parser tests run against the recorded device messages in `samples/`;
aggregation, rule evaluation and alarm state tests run without a database; the API tests boot the
application in memory, so they need neither PostgreSQL nor the broker.

## Replay recorded messages

See `samples/README.md`. In PowerShell the inner quotes must be escaped:

```powershell
docker cp samples\device-truck.txt backend-mosquitto-1:/tmp/s.txt
docker exec backend-mosquitto-1 sh -c 'while true; do while read -r t p; do mosquitto_pub -t \"$t\" -m \"$p\"; sleep 1; done < /tmp/s.txt; done'
```

Check the stored data:

```powershell
docker exec backend-postgres-1 psql -U tunnelwatch -d tunnelwatch -c "select * from gateways"
```

## Migrations

Requires the `dotnet-ef` tool (`dotnet tool install -g dotnet-ef`). To add a migration after changing the model:

```bash
dotnet ef migrations add <Name> --project src/TunnelWatch.Infrastructure --startup-project src/TunnelWatch.Api --output-dir Persistence/Migrations
```

## Project structure

Clean Architecture: dependencies point inwards, `Domain` → `Application` → `Infrastructure` → `Api`.
`Domain` references nothing, and `Application` holds the interfaces that `Infrastructure` implements,
so the parser and the rule evaluation can be tested without a database or a broker.

| Project | Content |
|---|---|
| `TunnelWatch.Domain` | domain models: signal, gateway, latest value, minute history, alarm rule, alarm, user |
| `TunnelWatch.Application` | message parser, alarm rule evaluation, login, storage and query interfaces |
| `TunnelWatch.Infrastructure` | MQTT subscription, EF Core DbContext, storage, migrations, JWT and password hashing |
| `TunnelWatch.Api` | controllers, DTOs, authentication and authorization, service registration |
| `tests/TunnelWatch.Application.Tests` | domain and application tests |
| `tests/TunnelWatch.Infrastructure.Tests` | infrastructure tests |
| `tests/TunnelWatch.Api.Tests` | endpoint tests against the application hosted in memory |