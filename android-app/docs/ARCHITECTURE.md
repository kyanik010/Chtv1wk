# NovaStream IPTV — Clean-Room Architecture

## Overview
NovaStream (`dev.novastream.iptv`) is a standalone, clean-room Android & Android TV IPTV player built with **Kotlin 2.1.10**, **Jetpack Compose**, **AndroidX Media3**, **Room 2.7**, and **DataStore Preferences**.

It uses a **single unified landscape-only UI (`sensorLandscape`)** shared across:
- **Android TV / TV Box / Smart TV:** D-Pad focus ring, `1.06x` focus scaling, TV overscan padding, media/channel hardware keys, smart `BackHandler`, and RTL directional arrow mirroring.
- **Mobile & Tablet Landscape:** Touch-first targets (`>=48dp`), tap/double-tap playback controls, horizontal seek drag, and vertical brightness/volume gestures.

Auto-detection is handled by `DeviceProfileDetector` with manual override (`AUTO / DPAD / TOUCH`) in Settings.

## Module Graph (Direct Gradle — No Composite `build-logic`)
- **`:app`** — Application shell (`NovaStreamApplication`, `AppContainer`, `MainActivity`), persistent landscape `NavigationRail`, type-safe Navigation Compose, `novastream://play` deep link, R8 minify & resource shrinking, dual-ABI splits (`armeabi-v7a`, `arm64-v8a`) + universal APK + AAB.
- **`:core:common`** — `AppResult`, `AppDispatchers`, `DeviceProfileDetector`, `SafeLogger` (redacts credentials/tokens), `Formatters`.
- **`:core:model`** — Serializable domain models and preferences (`Account`, `LiveChannel`, `VodMovie`, `VodSeries`, `VodEpisode`, `EpgProgram`, `Profile`, `WatchState`, `AppPreferences`).
- **`:core:designsystem`** — Themes (`Midnight`, `Forest`, `Lavender Dream`), bundled Latin fonts (`Nunito`, `Quicksand`) + Arabic font (`IBM Plex Sans Arabic`), `FocusableCard`, loaders/empty/error states, full EN (`values/strings.xml`) & AR (`values-ar/strings.xml`) localization.
- **`:core:database`** — Two Room databases with exported schemas:
  - `novastream_media_content.db` (13 entities, cascading deletes per server).
  - `novastream_epg_info.db` (5 entities, atomic `@Transaction replaceSourceAtomically`).
- **`:core:datastore`** — `LocalPreferencesStore` (DataStore) and `EncryptedCredentialStore` (Android Keystore `AES/GCM/NoPadding` 256-bit) + `PasscodeHasher` (`PBKDF2WithHmacSHA256`, 120,000 iterations, random 16-byte salt, constant-time compare).
- **`:core:network`** — `HttpClientFactory` (OkHttp), streaming `M3uStreamingParser`, `XtreamApiClient`, streaming `XmltvStreamingParser` + `EpgChannelMatcher`, `WebDavClient`, and `FtpClientWrapper`.
- **`:core:player-api`** — `VideoPlayerEngine` interface, `ExternalPlayerLauncher`, `PlaybackFallbackPolicy`.
- **`:core:player-media3`** — `Media3PlayerEngine` backed by `ExoPlayer` + `OkHttpDataSource` with auto-reconnect and track selection.
- **`:core:player-mpv`** — Optional stub module (`OptionalMpvPlayerEngine`) behind `enableMpv=false` gradle flag.
- **`:data:{accounts,epg,metadata,profiles}`** — Repository layer bridging databases, encrypted storage, preferences, and network clients.
- **`:feature:{onboarding,profiles,home,live,epg,vod,search,player,settings}`** — Unified landscape Compose screens.
- **`:testing`** — `FakeVideoPlayerEngine` and unit tests.

## Security & Privacy
- Zero reuse of legacy endpoints (`api.chillio.app`), Play PairIP wrappers (`com.pairip.*`), exported `PreviewActivity`, or third-party analytics/telemetry keys.
- All user credentials and optional metadata API keys (TMDB / Trakt / OpenSubtitles) are encrypted locally with Android Keystore AES-256-GCM.
- `android:allowBackup="false"`, `backup_rules.xml`, and `data_extraction_rules.xml` exclude databases, preferences, and encrypted stores from cloud backups and device transfer.
- JSON backup export/import explicitly omits passwords, tokens, and API keys.
- QR pairing encodes only playlist templates (`type`, `name`, `url`) — never passwords.
- Network security config permits HTTP cleartext solely because IPTV providers and LAN WebDAV/FTP servers frequently stream over HTTP; HTTPS always uses system trust anchors only.
- `SafeLogger` scrubs `password`, `pass`, `token`, `api_key`, `secret`, `auth`, `username`, and basic-auth URI segments before logging.

## Build & Release Signing
No keystore or secret is ever committed to the repository. Release signing is enabled automatically only when all four environment variables are supplied:
- `ANDROID_KEYSTORE_PATH`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

When absent, `:app:assembleRelease` and `:app:bundleRelease` produce clean unsigned artifacts for inspection or external signing via `apksigner` / `jarsigner`.
