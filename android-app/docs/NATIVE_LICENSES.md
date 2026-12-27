# Native Libraries, Fonts & Open-Source Licenses

## Bundled Fonts (`core/designsystem/src/main/res/font/`)
| Font Family | Files | License |
| :--- | :--- | :--- |
| **IBM Plex Sans Arabic** | `ibm_plex_sans_arabic_{light,regular,medium,semibold,bold}.ttf` | SIL Open Font License 1.1 (`docs/licenses/IBM_PLEX_SANS_ARABIC_OFL.txt`) |
| **Nunito** | `nunito_{light,regular,medium,semibold,bold}.ttf` | SIL Open Font License 1.1 (verified identical across reference assets) |
| **Quicksand** | `quicksand_{light,regular,medium,semibold,bold}.ttf` | SIL Open Font License 1.1 (verified identical across reference assets) |

## Core Runtime Dependencies
| Library | License | Notes |
| :--- | :--- | :--- |
| **AndroidX (Core, AppCompat, Activity, Lifecycle, Navigation, Compose, Room, DataStore)** | Apache License 2.0 | UI, architecture, persistence, RTL per-app locales |
| **AndroidX Media3 (ExoPlayer, HLS, DASH, RTSP, SmoothStreaming, OkHttp DataSource, UI)** | Apache License 2.0 | Primary media engine |
| **AndroidX Graphics Path** | Apache License 2.0 | Vector/shape path support |
| **Kotlin Stdlib, Coroutines, Serialization** | Apache License 2.0 | Language & async runtime |
| **OkHttp** | Apache License 2.0 | HTTP/2 networking & caching |
| **Coil 3** | Apache License 2.0 | Async poster/logo image loading |
| **Apache Commons Net** | Apache License 2.0 | FTP directory listing client |
| **ZXing Core** | Apache License 2.0 | Local QR pairing template encoder |
| **desugar_jdk_libs** | GPLv2 with Classpath Exception | `java.time` support on API 24–25 |

## Native ABI Policy
- Supported ABIs: **`armeabi-v7a`** (32-bit ARM) and **`arm64-v8a`** (64-bit ARM, 16 KB `PT_LOAD` alignment checked by `scripts/verify_native_abis.sh`).
- Zero legacy `.so` files from extracted APK archives are bundled or copied into this project.
- All native binaries (if any are contributed transitively by AndroidX/Jetpack AARs) are sourced strictly from Maven Central / Google Maven official artifacts and extracted uncompressed (`jniLibs.useLegacyPackaging = false`).
- Optional `libmpv` module (`:core:player-mpv`) is disabled by default (`enableMpv=false`) and contains only a pure-Kotlin stub.

## Reference `Sonixchill` Native Binary Audit (NOT Copied)
| File (`lib/arm64-v8a/`) | ELF / ABI | 16 KB Align | License / Findings |
| :--- | :--- | :--- | :--- |
| `libplayer.so` (22 KB) | ELF64 `aarch64` | `0x4000` (OK) | Exports standard `Java_is_xyz_mpv_MPVLib_*` JNI bridge (Clang 21.0.0) |
| `libmpv.so` (5.77 MB) | ELF64 `aarch64` | `0x4000` (OK) | Links `libav*`, `libsw*`, `libc++_shared`, `libmediandk`, `libaaudio`, `libOpenSLES` |
| `libavcodec.so` (12.14 MB) | ELF64 `aarch64` | `0x4000` (OK) | Contains `enable-gpl`, `enable-version3`, `x264` (**GPLv3**) |
| `libavfilter/format/util/swresample/swscale` | ELF64 `aarch64` | `0x4000` (OK) | Companion FFmpeg libraries for `libmpv.so` |
| `lib/armeabi-v7a/libc++_shared.so`, `libplayer.so` | ELF32 `ARM` | `0x1000` | 32-bit ARM (16 KB rule applies to 64-bit ABIs) |

- `:core:player-mpv` now implements the **complete real `is.xyz.mpv.MPVLib` JNI bridge and `OptionalMpvPlayerEngine`**, dynamically checking `System.loadLibrary("mpv")` + `System.loadLibrary("player")` with graceful fallback to Media3 when native binaries are absent.
- The extracted GPLv3 `.so` binaries from `Sonixchill` are **intentionally NOT copied** into this repository to avoid licensing violations. Supply a compliant dual-ABI 16 KB-aligned build (with full GPLv3/LGPL source-offer compliance) in `jniLibs/` to activate MPV automatically.
