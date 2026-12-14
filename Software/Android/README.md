# TunnelWatch Android

The main TunnelWatch client. It connects to saved CAN gateways, shows the live values of their
signals, lets the user define alarm rules and notifies them when a rule fires. Kotlin and Jetpack
Compose.

Data reaches the app two ways: straight from the gateway's CAN App when the user is on the same
network as the machine, and through the TunnelWatch backend when they are not.

## Requirements

- Android Studio, latest stable version
- an emulator or device on API 30 or newer (`minSdk 30`, `compileSdk 37`)
- a running backend with its secrets set — see [`../Backend/README.md`](../Backend/README.md)

Gradle and the JDK are fetched by the Gradle wrapper, so there is nothing to install by hand. The
first sync takes a while.

## Run

Open the `Software/Android` folder in Android Studio — not the repository root — wait for Gradle sync,
pick an emulator and press Run.

The app opens on the login screen. Log in as `admin` with the password set in `Seed:AdminPassword`
when the backend was configured. The backend has to be running.

An emulator does not reach the host as `localhost`, so the backend address defaults to
`http://10.0.2.2:5161/` (`DEFAULT_BASE_URL` in `ws/src/main/java/hr/foi/tunnelwatch/ws/NetworkService.kt`).
For a phone connected over USB, see section 5 of the setup guide on Confluence.

## Screens

| Tab | What it does |
|---|---|
| Gateways | saved gateways: add, edit, delete, and whether each one is reachable |
| Dashboard | live signal values and favourites — **still a placeholder on `develop`** |
| Alarms | alarm rules: threshold, duration, hysteresis, severity, repeat suppression |
| More | log out |

## Modules

| Module | Content |
|---|---|
| `:app` | screens, ViewModels, navigation, Room database, session, manual DI in `AppContainer` |
| `:core` | domain models and the interfaces the other modules implement; no networking or persistence |
| `:ws` | backend client: Retrofit services, DTOs, mappers, repository implementations, auth interceptor |
| `:alarm_rules` | alarm rule screens and their ViewModels |
| `:notification_local` | local alarm notifications, channels and the notification permission |

Interfaces live in `:core` and their implementations in whichever module owns the technology. A screen
therefore depends on `AlarmRuleRepository`, not on Retrofit, and a ViewModel can be tested against a
fake instead of a running backend. `AppContainer` is where the real implementations get wired in once,
for the whole application.

## Login and session

| Piece | Module |
|---|---|
| `AuthRepository`, `TokenStorage` — the interfaces | `:core` |
| `WsAuthRepository`, `AuthService`, `AuthInterceptor` | `:ws` |
| `SessionManager`, `EncryptedTokenStorage`, login screen and ViewModel | `:app` |

The token is stored encrypted and survives a restart, so a user who has logged in once goes straight
to the gateway list, even with no connection. `AuthInterceptor` attaches the token to every backend
call. Logging out clears it and returns to the login screen.

## Tests

```bash
./gradlew testDebugUnitTest
```

Unit tests only — no device or emulator needed. ViewModels run against fake repositories and the
backend client against a fake Retrofit service.

The HTML report of each module lands in `<module>/build/reports/tests/testDebugUnitTest/index.html`.
