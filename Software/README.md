# Software

The four parts of TunnelWatch. Each folder has its own README with requirements, how to run it and how
it is structured.

| Folder | What it is | Stack |
|---|---|---|
| [`Android`](Android) | the main client: gateways, live signals, alarm rules, notifications | Kotlin, Jetpack Compose, Room, Retrofit |
| [`Backend`](Backend) | MQTT ingestion, storage, alarm evaluation, REST API | ASP.NET Core (.NET 10), EF Core, PostgreSQL |
| [`Web`](Web) | machine list and latest signal values for the site manager | React, TypeScript, Vite |
| [`Tools/tdce-simulator`](Tools/tdce-simulator) | stands in for the TDC-E gateway during development | Python |

## Which order to start them in

1. `Backend` — the broker and database through `docker compose`, then the API. Everything else talks
   to it, and it is where the login account comes from.
2. `Tools/tdce-simulator` — gives you a machine with changing signal values without real hardware.
3. `Android` and/or `Web` — log in as `admin`.

The whole sequence, with a checklist to verify each step, is in the
[Development environment setup guide](https://peti-element.atlassian.net/wiki/spaces/PELEMENT/pages/15761409/Development+environment+setup+guide)
on Confluence.
