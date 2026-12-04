# RepairFlow for Android

Native Android client for [RepairFlow](https://github.com/Argorice/RepairFlow) — job management for a
device repair shop. Customers submit repair requests and follow them live, technicians diagnose and
build estimates, managers see the whole workshop. Same backend, same accounts as the
[web app](https://repair-flow-ruddy.vercel.app).

*[По-русски](README.ru.md)*

**[Download the APK](https://github.com/Argorice/RepairFlowMobileApp/releases/latest)** — Android 8.0+.
On the sign-in screen pick a demo role: customer, technician or manager. No sign-up.

> The demo API runs on a free tier and sleeps when idle. The first sign-in after a break can take up
> to a minute — the app says so instead of spinning silently.

## What's inside

- **Three roles, one app.** A customer sees their own requests, approves or declines an estimate,
  chats with the technician and adds photos straight from the camera. A technician moves requests
  through diagnostics and repair, builds the estimate, writes internal notes. A manager gets a
  dashboard, assigns technicians and manages people.
- **Live updates.** While a request is open the app listens to the SignalR hub: a status change or a
  new message from someone else appears in place, with a short notice.
- **Adaptive layout.** Bottom navigation on phones, a navigation rail on tablets and unfolded
  foldables; on wide screens the request list and the open request sit side by side.
- **Light and dark themes, English and Russian** — switchable in the app, independent of the system.
  The server answers errors in the chosen language too.
- **Careful with the session.** The access token lives in memory only; the refresh token is kept
  encrypted with a key from the Android Keystore. A 401 triggers a single synchronized refresh, then
  the original call is retried.

## Stack

Kotlin 2.1 · Jetpack Compose (Material 3) · Navigation Compose · ViewModel + StateFlow · Retrofit +
OkHttp · kotlinx.serialization · Coil · AndroidX SplashScreen · Gradle version catalog · R8.

No DI framework and no SignalR SDK on purpose: the dependency graph is small enough for a hand-written
container, and the hub client is one class — the JSON hub protocol over an OkHttp WebSocket
(handshake, invocations, pings, reconnect with backoff).

## Structure

```
app/src/main/java/com/argorice/repairflow
├── data        models, Retrofit API, auth (cookie jar + Keystore), SignalR client, file helpers
├── core        error mapping (ProblemDetails → readable text), formatting, snackbar queue
├── ui          theme tokens shared with the web app, components, adaptive shell and navigation
└── feature     login · requests · request details · new request · dashboard · people · profile
```

## Build

Requires JDK 17. The Android SDK is picked up by Android Studio or `ANDROID_HOME`.

```bash
./gradlew assembleDebug        # debug build, installs side by side with the release one
./gradlew assembleRelease      # minified release; unsigned unless the variables below are set
```

Release signing reads `RF_KEYSTORE_PATH`, `RF_KEYSTORE_PASSWORD`, `RF_KEY_ALIAS` and
`RF_KEY_PASSWORD` from the environment.

## Releases

GitHub Actions builds the release APK on every push. Pushing a `v*` tag signs the build with the key
from repository secrets (`RF_KEYSTORE_BASE64` and the three values above) and attaches the APK to a
GitHub Release.

The API address is set in `app/build.gradle.kts` (`API_URL`).
