# CLEANUP LOG — Gate 1.5 (Safe Cleanup)

- **Branch:** `challllllll1`
- **Baseline Commit:** `0e18d4bf2f00cc30cd966cc99dcde251cf01dbf3`
- **Verified before deletion:** Base `AndroidManifest.xml` (21,612 bytes) and all 10 Latin TTF fonts (`nunito_*`, `quicksand_*`) inside `app.lumoslabs.chillio.zip` matched `Chillio1.zip` byte-for-byte.
- **Removed:** **63 top-level entries / 671 tracked files / 157,834,577 bytes (150.52 MiB)**
- **Kept intentionally:** `analysis-report/` (11 forensic docs), `docs/ASSET_MAPPING.md` (`de05f45d44b6b2516df730bee17ff0014ec7029035f563d8e12d098b291a1c84`), `.gitignore`, `android-app/`, and the AI Studio web template copies (`package.json`, `bun.lock`, `index.html`, `metadata.json`, `tsconfig.json`, `vite.config.ts`, `.env.example`, `src/`).

## Extracted & Bundled Fonts (`android-app/core/designsystem/src/main/res/font/`)

| Font File | Size (bytes) | SHA-256 | License |
|---|---:|---|---|
| `ibm_plex_sans_arabic_bold.ttf` | 246,992 | `691e0c891a38637ae6bbdb69700f8042cb0724a137bee615068ffdb92244f61f` | SIL OFL 1.1 (`IBM_PLEX_SANS_ARABIC_OFL.txt`) |
| `ibm_plex_sans_arabic_light.ttf` | 238,564 | `0af9d1effbb36ff74d13c64f752c771ecb9162a451cf151c5425f4d00d4daa7c` | SIL OFL 1.1 (`IBM_PLEX_SANS_ARABIC_OFL.txt`) |
| `ibm_plex_sans_arabic_medium.ttf` | 242,100 | `b8363ab9f733dfa4f8e96b8b2102c24b5cf4110fb96d1d3d9a9412f6fb49cf74` | SIL OFL 1.1 (`IBM_PLEX_SANS_ARABIC_OFL.txt`) |
| `ibm_plex_sans_arabic_regular.ttf` | 235,924 | `6f611412270a132bbac838da9259d4c68569b4175f3b3b8fa3fa36a30b56dab9` | SIL OFL 1.1 (`IBM_PLEX_SANS_ARABIC_OFL.txt`) |
| `ibm_plex_sans_arabic_semibold.ttf` | 244,616 | `597bd5502e5997be4414e4c9c88834b30ff3784250c84f20bce2b20e53ebd467` | SIL OFL 1.1 (`IBM_PLEX_SANS_ARABIC_OFL.txt`) |
| `nunito_bold.ttf` | 39,240 | `642c1ef40832cdd5e05b1e637cdbc47e696d36e4c4fb1ac0440b5e92687b3772` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `nunito_light.ttf` | 39,280 | `b5d71138ce9349775c6a4f39ed1da520187587f135112d47a418448cf52531b8` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `nunito_medium.ttf` | 39,332 | `5ba31ada069329f8002147dbfe9e2f9de27265b481949a95fe556ef05eb29699` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `nunito_regular.ttf` | 39,288 | `6577b55338c895e39a55f2e233556e72ebf1b95e3a9f1f64530586ed913e0a31` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `nunito_semibold.ttf` | 39,380 | `6cbd0848d1651d883736fd241be2ebded5cd0f3a06f7dbb9d5ec116ef46f4092` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `quicksand_bold.ttf` | 96,204 | `f3d4b33309aeccaede4e371a935608af5be8f640ed51af6f393a523c02e24f1a` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `quicksand_light.ttf` | 97,096 | `6886a0cc046f686511ac860f8c19cd16bef5a91ab2ba46b3f76507454718abe6` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `quicksand_medium.ttf` | 94,616 | `a758c1bccf8fb64e03506b7b1fc39dea3a298829e3a25602bd1e65303abad9da` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `quicksand_regular.ttf` | 95,440 | `766f6d81bc3ddc2201ec59be9b18d917e1f6fbb8600c69b573791bb7d01ac94c` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |
| `quicksand_semibold.ttf` | 34,496 | `cab75bf7d598a2e68bd34e251cddc8a9be0c994279b7fb486510b5cbea7f5242` | Extracted from `app.lumoslabs.chillio.zip` (SIL OFL / Google Fonts) |

## Removed Top-Level Entries

| Entry | Deleted Files |
|---|---:|
| `AndroidManifest.xml` | 1 |
| `Chillio1.zip` | 1 |
| `DebugProbesKt.bin` | 1 |
| `META-INF/` | 118 |
| `app-update-ktx.properties` | 1 |
| `app-update.properties` | 1 |
| `app.lumoslabs.chillio.zip` | 1 |
| `assets/` | 3 |
| `billing.properties` | 1 |
| `classes.dex` | 1 |
| `classes2.dex` | 1 |
| `classes3.dex` | 1 |
| `classes4.dex` | 1 |
| `client_analytics.proto` | 1 |
| `config.armeabi_v7a/` | 14 |
| `config.de/` | 3 |
| `config.es/` | 3 |
| `config.fr/` | 3 |
| `config.it/` | 3 |
| `config.ja/` | 3 |
| `config.ko/` | 3 |
| `config.pt/` | 3 |
| `config.ru/` | 3 |
| `config.tr/` | 3 |
| `config.xhdpi/` | 57 |
| `config.zh/` | 3 |
| `core-common.properties` | 1 |
| `firebase-analytics.properties` | 1 |
| `firebase-encoders-proto.properties` | 1 |
| `firebase-encoders.properties` | 1 |
| `firebase-measurement-connector.properties` | 1 |
| `icon.png` | 1 |
| `integrity.properties` | 1 |
| `kotlin/` | 8 |
| `lib/` | 12 |
| `libandroidx.graphics.path.so` | 1 |
| `libavcodec.so` | 1 |
| `libavdevice.so` | 1 |
| `libavfilter.so` | 1 |
| `libavformat.so` | 1 |
| `libavutil.so` | 1 |
| `libc++_shared.so` | 1 |
| `libdatastore_shared_counter.so` | 1 |
| `libmpv.so` | 1 |
| `libplayer.so` | 1 |
| `libswresample.so` | 1 |
| `libswscale.so` | 1 |
| `manifest.json` | 1 |
| `play-services-auth-blockstore.properties` | 1 |
| `play-services-base.properties` | 1 |
| `play-services-basement.properties` | 1 |
| `play-services-location.properties` | 1 |
| `play-services-measurement-api.properties` | 1 |
| `play-services-measurement-base.properties` | 1 |
| `play-services-measurement-impl.properties` | 1 |
| `play-services-measurement-sdk-api.properties` | 1 |
| `play-services-measurement-sdk.properties` | 1 |
| `play-services-measurement.properties` | 1 |
| `play-services-places-placereport.properties` | 1 |
| `play-services-stats.properties` | 1 |
| `play-services-tasks.properties` | 1 |
| `res/` | 383 |
| `stamp-cert-sha256` | 1 |
