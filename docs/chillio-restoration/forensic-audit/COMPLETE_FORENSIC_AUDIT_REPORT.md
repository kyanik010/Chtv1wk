# التقرير الجنائي والهندسي الشامل لمستودع Sonixchill وتطبيقه على Chtv1wk (`challllllll1`)

> **ملاحظة منهجية:** جميع الأرقام والنتائج الواردة في هذا التقرير مستخرجة مباشرة بالتحليل البرمجي الفعلي لملفات المستودع المرجعي `Sonixchill` (التزام `7d0ad963f9f0b5ed0b7cf13ddc588ea6da34da3c`) ومقارنتها فعلياً بفرع `challllllll1` في `Chtv1wk`. بقي `Sonixchill` للقراءة والتحليل فقط دون أي تعديل، ولم يُنسخ أي ملف ثنائي `.so` مرخص بـ GPLv3.

---

## 1. نطاق الفحص وبيانات المستودعات
- **المستودع المرجعي (قراءة فقط):** `https://github.com/kyanik010/Sonixchill` — الفرع `main` — الالتزام `7d0ad963f9f0b5ed0b7cf13ddc588ea6da34da3c`
- **الحزمة المرجعية:** `app.lumoslabs.chillio` — الإصدار `1.4.0` (`versionCode=177`) — `minSdk=24`, `targetSdk=36`, `compileSdk=36`
- **المشروع الأساسي (الفرع الوحيد المعدّل):** `https://github.com/kyanik010/Chtv1wk` — الفرع `challllllll1` (نقطة الأساس قبل هذه الجولة: `8058bd5` — CI Run #18 ناجح)
- **الفروع المحمية (لم تُمس):** `main` (`b9feecc`), `Chilphone` (`69b55cd`), `backup/challllllll1-before-full-restoration-20261227` (`4e1ea83`)
- **الملفات المساعدة المولّدة:**
  - `SONIXCHILL_FILE_MANIFEST.csv` (جرد كامل لكل ملف بـ SHA-256 والحجم والنوع الحقيقي)
  - `FORENSIC_SUMMARY.json` (تفصيل ملفات DEX وELF `.so` والموارد)
  - `SONIXCHILL_ANDROID_MANIFEST_DECODED.xml` (تفكيك كامل للـ `AndroidManifest.xml` الثنائي — 282 سطراً)
  - `COMPONENT_MATRIX.json` (مصفوفة المكونات A–E والكلاسات والجداول والروابط)

## 2. الجرد الكامل لملفات `Sonixchill`
- **إجمالي الملفات (باستثناء `.git`):** **885** ملفاً
- **إجمالي الحجم:** **86,008,183** بايت (`82.02 MB`)
- **ملفات غير قابلة للقراءة:** **0**
- **بصمات SHA-256 الفريدة:** **794**
- **مجموعات التكرار:** **25** مجموعة (**91** نسخة مكررة/مطابقة)

| النوع الحقيقي للملف | العدد |
|---|---:|
| `BINARY_AXML` | 463 |
| `PNG` | 215 |
| `TEXT` | 148 |
| `ELF_SO` | 28 |
| `BINARY_OTHER` | 11 |
| `FONT_TTF_OTF` | 10 |
| `DEX` | 3 |
| `JSON_TEXT` | 3 |
| `ARSC_TABLE` | 1 |
| `ART_PROFILE` | 1 |
| `ART_PROFILE_META` | 1 |
| `WEBP` | 1 |

## 3. تحليل `AndroidManifest.xml` الثنائي
- **الصلاحيات الرئيسية:** `INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION`, `READ_EPG_DATA`, `WRITE_EPG_DATA`, `com.android.vending.BILLING`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_AD_ID`
- **المكوّنات:** `ChillioApplication`, `MainActivity` (`LEANBACK_LAUNCHER` + `chillio://play`), `FileProvider` (تحديث APK), `LauncherContentProvider`, `TopShelfProvider` (`:topshelf`), خدمات `Firebase`/`Crashlytics`/`AppCheck`, وأنشطة `Billing`/`RevenueCat`.
- **حزم المشغلات الخارجية في `<queries>`:** VLC, MX Player (Ad/Pro), Just Player, MPV, ChillHub.

## 4. تحليل ملفات DEX الثلاثة (`dex037`)
- **الحجم الإجمالي لـ DEX:** `12,722,224` بايت
- **الإجمالي:** **13,644** كلاس (`10,478` مشوّشة بـ R8) — **78,196** دالة — **48,803** حقل — **63,752** نص.

| الملف | الحجم (بايت) | الكلاسات | الدوال | الحقول | النصوص |
|---|---:|---:|---:|---:|---:|
| `` | 0 | 0 | 65,536 | 42,272 | 52,443 |
| `` | 0 | 0 | 1,359 | 427 | 1,059 |
| `` | 0 | 0 | 11,301 | 6,104 | 10,250 |

### الكلاسات غير المشوّشة ضمن `app.lumoslabs.chillio.*` (10)
- `classes.dex` → `Lapp/lumoslabs/chillio/ChillioApplication;`
- `classes.dex` → `Lapp/lumoslabs/chillio/MainActivity;`
- `classes.dex` → `Lapp/lumoslabs/chillio/data/content/db/ChillioLocalMediaContentDatabase;`
- `classes.dex` → `Lapp/lumoslabs/chillio/data/content/db/ChillioLocalMediaContentDatabase_Impl;`
- `classes.dex` → `Lapp/lumoslabs/chillio/data/epg/db/ChillioIPTVEPGDatabase;`
- `classes.dex` → `Lapp/lumoslabs/chillio/data/epg/db/ChillioIPTVEPGDatabase_Impl;`
- `classes.dex` → `Lapp/lumoslabs/chillio/data/ipc/LauncherContentProvider;`
- `classes.dex` → `Lapp/lumoslabs/chillio/data/ipc/TopShelfProvider;`
- `classes.dex` → `Lapp/lumoslabs/chillio/domain/updater/SideloadApkWorker;`
- `classes3.dex` → `Lapp/lumoslabs/chillio/core/di/TmdbDateAdapter;`

## 5. خريطة قاعدة البيانات (SQLite / Room) من DEX
تم استخراج **84** اسماً لجدول:
`Dependency`, `Preference`, `SystemIdInfo`, `WorkName`, `WorkProgress`, `WorkSpec`, `WorkTag`, `_new_SystemIdInfo`, `_new_WorkSpec`, `_new_sessions`, `app2`, `apps`, `audience_filter_values`, `cast`, `collections`, `companies`, `conditional_properties`, `consent_settings`, `default_event_params`, `diagnostic_signals`, `epg_channel`, `epg_channel_displayname`, `epg_program`, `epg_server`, `epg_source`, `episodes`, `event_filters`, `events`, `events_snapshot`, `failed_series_search`, `fetched_files`, `file`, `genres`, `invalid_tmdb_ids`, `iptv_category`, `iptv_content_category`, `iptv_live_stream`, `iptv_series`, `iptv_series_episode`, `iptv_video`, `keywords`, `main_event_params`, `movie_cast`, `movie_companies`, `movie_keywords`, `movies`, `networks`, `no_data_mode_events`, `property_filters`, `queue`, `raw_events`, `raw_events_metadata`, `room_master_table`, `seasons`, `server`, `server_content`, `sessions`, `sessions_confirmation_launches`, `sessions_install_constraints`, `sessions_install_failures`, `sessions_install_modes`, `sessions_install_preapproval`, `sessions_install_uris`, `sessions_installer_types`, `sessions_last_install_timestamps`, `sessions_names`, `sessions_native_session_ids`, `sessions_notification_ids`, `sessions_package_names`, `sessions_package_sources`, `sessions_plugins`, `sessions_progress`, `sessions_uninstall_failures`, `sessions_uninstaller_types`, `sessions_update_ownership`, `show_cast`, `show_companies`, `show_genres`, `show_networks`, `trigger_uris`, `tv_show_episodes`, `tv_shows`, `upload_queue`, `user_attributes`

## 6. خريطة الروابط والخدمات الخارجية المكتشفة (29)
- `https://account.chillio.app`
- `https://account.chillio.app/link?code=`
- `https://account.chillio.app/premium`
- `https://api-diagnostics.revenuecat.com/`
- `https://api-paywalls.revenuecat.com/`
- `https://api.chillio.app`
- `https://api.github.com/repos/`
- `https://api.github.com/repos/AppleChillVibez/chillio-tv-releases/releases?per_page=20`
- `https://api.mdblist.com/`
- `https://api.opensubtitles.com/api/v1/`
- `https://api.put.io/v2/`
- `https://api.put.io/v2/files/`
- `https://api.revenuecat.com/`
- `https://api.revenuecat.com/force-server-failure`
- `https://api.themoviedb.org/3/`
- `https://api.trakt.tv/`
- `https://api.trakt.tv/users/settings`
- `https://beta.api.chillio.app`
- `https://chillio.app`
- `https://chillio.app/feedback`
- `https://chillio.app/legal`
- `https://firebase-settings.crashlytics.com/spi/v2/platforms/android/gmp/`
- `https://firebaseinstallations.googleapis.com/v1/`
- `https://image.tmdb.org/t/p/`
- `https://image.tmdb.org/t/p/original`
- `https://image.tmdb.org/t/p/w185`
- `https://image.tmdb.org/t/p/w780`
- `https://put.io/link?code=`
- `https://raw.githubusercontent.com/`

## 7. تحليل الموارد الثنائية وملف `resources.arsc`
- **إجمالي النصوص العالمية في `resources.arsc`:** `14,018` نصاً
- **إجمالي الملفات المرتبطة في `resources.arsc`:** `760` ملفاً
- **تفكيك ملفات `BINARY_AXML` (463 ملفاً):**
  - `1` ملف `AndroidManifest.xml`
  - `95` ملفاً قياسياً من المكتبات (`abc_`, `mtrl_`, `m3_`, `exo_`, `media3_`...)
  - `353` أيقونة Phosphor Vector (`ic_*_duotone/light/thin/bold/fill/regular`)
  - `14` مورداً مخصصاً/آخر (`ic_channel_placeholder`, `ic_chevron_down`, `ic_confetti_star`, `ic_search`, `ic_settings`, `ackpine_fade_out`, `backup_rules`, `update_file_paths`, إلخ) — الأيقونات الخمس المخصصة **موجودة بالفعل** في `Chtv1wk`.
- **الخطوط (`10` ملفات TTF):** جميعها مطابقة ببصمة SHA-256 بنسبة **100%** لملفات `nunito_*` و`quicksand_*` في `Chtv1wk`.
- **ملفات Lottie وWebP:**
  - `res/bV.json` (33,143 B) ≡ `loading_animation.json` (تطابق SHA-256)
  - `res/dy.json` (3,498 B) ≡ `loading_animation_watchio.json` (تطابق SHA-256)
  - `res/ue.webp` (34,848 B) ≡ `premium_badge.webp` (تطابق SHA-256)
- **الصور المخصصة (`PNG/WEBP`):** 216 إجمالاً (148 قياسية من المكتبات + 68 مخصصة). جميع الشعارات الـ 11 لمنصات البث (بما فيها `Paramount+` و`Peacock`) والأيقونات الـ 6 للحسابات و`chillio_logo` (2560×1536) وأيقونات التقييم الـ 7 (`rating_*`) مستعادة بأعلى دقة متوفرة في `Chtv1wk`. الـ 32 ملفاً غير المطابقة ببصمة SHA-256 في `Sonixchill` هي نسخ ذات كثافة/دقة أقل لنفس الموارد الـ 18 التي تمّت ترقيتها بالفعل.

## 8. تحليل المكتبات الأصلية (`lib/*.so` — 28 ملفاً)
- **`arm64-v8a` (12 ملفاً):** جميعها `ELF64 aarch64` بمحاذات `PT_LOAD = 0x4000` (متوافقة مع 16 KB)، مبنية بـ Clang 21.0.0.
- **`armeabi-v7a`:** تشمل `libc++_shared.so` و`libplayer.so` بمحاذاة `0x1000`.
- **`x86` و`x86_64`:** تحتوي فقط على `libandroidx.graphics.path.so` و`libdatastore_shared_counter.so` (لا يوجد MPV/FFmpeg).
- **`libplayer.so`:** يصدّر 17 رمز JNI (`Java_is_xyz_mpv_MPVLib_*`) تطابق تماماً جسر `MPVLib.kt` في `Chtv1wk`.
- **الترخيص:** `libavcodec.so` مبنية بخيارات `enable-gpl`, `enable-version3`, `x264` (**GPLv3**). لذلك **لم يتم نسخ أي ملف `.so`** إلى `Chtv1wk` حفاظاً على الامتثال القانوني.

## 9. الملفات النصية والأخرى (`TEXT` / `BINARY_OTHER` / `ART_PROFILE`)
- `105` ملفات `META-INF/*.version` (بيانات إصدارات مكتبات AndroidX)
- `5` ملفات `META-INF/services/*`
- `assets/PublicSuffixDatabase.list` (132,737 B — قائمة نطاقات عامة)
- `assets/dexopt/baseline.prof` و`baseline.profm` (مرتبطة بكلاسات Chillio المشوّشة ولا يمكن نقلها)
- `META-INF/CHILLIO-.RSA` (شهادة توقيع خاصة بـ Chillio)
- `kotlin/*.kotlin_builtins` و`DebugProbesKt.bin` (ملفات بيئة Kotlin قياسية)

## 10. تصنيف المكونات القابلة لإعادة الاستخدام (A–E)
### الفئة A: مستعادة ومفعّلة بالفعل في `Chtv1wk` (الالتزام `3664397` وما بعده)
- High-res visual assets (chillio_logo 2560x1536, 11 media_provider_* incl. Paramount+ & Peacock, 6 account_* icons, 10 fonts Nunito/Quicksand, 2 Lottie animations, premium_badge.webp, rating_* badges)
- TMDB API client + MDBList multi-source ratings (IMDb, TMDB, RT Tomatometer/Popcornmeter, Metacritic) + Directors/Cast + YouTube trailer intent
- OpenSubtitles REST search & download client
- Trakt.tv device-code OAuth pairing, disconnect, watched & watchlist sync
- MPVLib JNI bridge matching all 17 exported symbols in libplayer.so + safe fallback engine
- BackupPayload v2 (profiles, accountTemplates, watchStates, favorites, customFolders, preferences)
- Audio sync delay stepper (audioDelayMs), auto-play countdown, 301/301 EN/AR string parity

### الفئة B: نُفّذت في هذه الجولة داخل `challllllll1`
- Live channel naming cleanup & emoji stripping utility + Settings toggles
- EPG relative time formatter (Ended Xm ago / Xh Ym left / In Xm) + EPG source enable/disable & type labels
- Real Put.io API v2 client (device-code auth, token verify, file listing, direct stream URL)
- TMDB Collections API support + rating source subtitle labels (Tomatometer®, Popcornmeter®, Metascore, Votes)
- 7-level Parental Max Rating filter + Delete All Watch States + independent sort orders + account refresh frequency
- Advanced Player Preferences (MPV hwdec, deinterlace, tone-mapping, tunneled playback, audio channels, audio passthrough/SPDIF)
- OpenSubtitles username/password login & /languages endpoint support

### الفئة C: ميزات محلية مستقبلية اختيارية
- Android TV TopShelfProvider / LauncherContentProvider home screen channels
- In-app APK updater via GitHub Releases API + DownloadManager/PackageInstaller
- Full TV Guide live preview player overlay (muted preview in EPG)
- Extended subtitle appearance presets (font weight, background none/transparent/solid, 10 colors, position)
- Content Reload selector modal (per-account Live/Movies/Shows refresh)

### الفئة D: محجوبة قانونياً أو أمنياً (لم تُنسخ)
- Sonixchill libmpv.so / libav*.so / libsw*.so / libplayer.so (FFmpeg GPLv3 + x264; must build/ship compliant binaries separately)
- META-INF/CHILLIO-.RSA signing certificate (proprietary signature)
- assets/dexopt/baseline.prof & baseline.profm (bound to Chillio R8 obfuscated classes)

### الفئة E: مرتبطة بخادم/منظومة Chillio الخاصة (غير قابلة للنقل)
- api.chillio.app / account.chillio.app cloud sync backend
- ChillLink / CLP account linking & Managed Accounts & Link by Phone
- RevenueCat & Google Play Billing product IDs / entitlement checks
- Firebase Analytics / Crashlytics / AppCheck Play Integrity / AdServices
- app.lumoslabs.chillhub launcher IPC protocol

## 11. التحسينات البرمجية المنفّذة في هذه الجولة
1. **`core/model/.../Models.kt`:** إضافة `ParentalRatingLevel` (7 مستويات)، `AccountRefreshFrequency`، `MpvHwdecMode`، `AudioChannelsMode`، وحقول `PlayerPreferences`/`AppPreferences` الجديدة بقيم افتراضية متوافقة رجعياً.
2. **`core/common/.../ChillioFormatters.kt` + `ChillioFormattersTest.kt`:**
   - `LiveChannelNameFormatter`: تنظيف بادئات القنوات وتنسيقات `[HD]/[FHD]/|4K|` وإزالة/إبقاء الرموز التعبيرية دون إرجاع نص فارغ.
   - `EpgRelativeTimeFormatter`: حساب وعرض الوقت النسبي لبرامج EPG (`Ended X min ago`, `X hr Y min left`, `In X min`).
   - `RatingBadgeLabels`: تسميات مصادر التقييم (`Tomatometer®`, `Popcornmeter®`, `Metascore`, `TMDB Votes`).
3. **`core/player-mpv/.../OptionalMpvPlayerEngine.kt`:** إضافة `applyAdvancedPreferences(prefs)` لتمرير `hwdec`, `deinterlace`, `tone-mapping`, `audio-channels`, `audio-spdif` إلى MPV بأمان عند توفر المكتبات الأصلية.
4. **`data/metadata/.../MetadataApiClients.kt` + `MetadataRepository.kt` + `MetadataApiClientsTest.kt`:**
   - عميل **`PutIoApiClient`** حقيقي لـ Put.io API v2 (`https://api.put.io/v2/`, `https://put.io/link?code=`, رمز OOB، معلومات الحساب، استعراض الملفات، رابط البث).
   - دعم **TMDB Collections** (`/collection/{id}`).
   - دعم **OpenSubtitles Login** (`/login`) و**Languages** (`/infos/languages`).
   - دالة **`clearAllWatchStates()`** لمسح سجل المشاهدة بالكامل.
5. **واجهات المستخدم والترجمة:**
   - `LiveScreen.kt` (+ إضافة `:core:common` في `build.gradle.kts`): تطبيق تنظيف الأسماء وإخفاء/إبقاء الإيموجي وفرز الأقسام/القنوات المستقل.
   - `EpgScreen.kt`: عرض الوقت النسبي في شريط البرنامج المختار.
   - `SettingsScreen.kt`: عناصر تحكم لفرز أقسام/قنوات المباشر، تنظيف الأسماء والإيموجي، الحد الأقصى للتصنيف العمري (7 مستويات)، تكرار تحديث الحسابات، إعدادات MPV/الصوت المتقدمة، وزر حذف سجل المشاهدة بالكامل مع نافذة تأكيد.
   - `values/strings.xml` + `values-ar/strings.xml`: **316** مفتاحاً بالإنجليزية و**316** بالعربية مع صفر تكرار وصفر تعارض في المحددات.

## 12. نتائج الفحص الثابت (قبل البناء على GitHub Actions)
- **توافق النصوص EN/AR:** 316 / 316 (صفر تكرار، صفر نواقص، صفر تعارض محددات)
- **مراجع `DsR.string.*` / `R.string.*`:** صفر مراجع مفقودة
- **ملفات XML:** 220 / 220 سليمة
- **ملفات PNG:** 40 / 40 سليمة الترويسة
- **ملفات `.so` داخل `Chtv1wk`:** 0 (متوافق قانونياً)
- **مفاتيح سرية / PATs:** 0
- **توازن الأقواس والاستيرادات:** سليم في جميع ملفات Kotlin المعدّلة والجديدة

## 13. ما يتبقى غير مكتمل (بشفافية تامة)
- **البناء الفعلي على جهاز Android حقيقي / TV:** لا تتوفر بيئة `adb` أو جهاز حقيقي هنا؛ البناء والاختبارات وLint تُنفّذ عبر GitHub Actions.
- **مفاتيح API الخارجية:** ميزات TMDB / MDBList / OpenSubtitles / Trakt / Put.io تتطلب مفاتيح المستخدم الخاصة في الإعدادات (لا توجد مفاتيح مدمجة).
- **مكتبات MPV الأصلية (`.so`):** يتطلب تفعيل MPV الفعلي بناء أو إرفاق ثنائيات متوافقة ترخيصياً مع محاذاة 16 KB (وإلا يعود التطبيق تلقائياً بأمان إلى Media3).
- **ميزات Chillio السحابية الخاصة (الفئة E):** المزامنة السحابية لـ Chillio وChillLink والدفع via RevenueCat لا يمكن استنساخها دون الخادم الخاص.

## 14. الامتثال والحماية
- لم يُلمس المستودع `Sonixchill` ولا الفروع `main` / `Chilphone` / `backup/challllllll1-before-full-restoration-20261227`.
- لم تُحفظ أي رموز PAT في الكود أو المستودع أو إعدادات Git.

## 15. الخلاصة
تم إتمام الجرد الجنائي الكامل لـ **885** ملفاً في `Sonixchill` (`82.02 MB`) واستخراج كل المكونات التقنية القابلة لإعادة الاستخدام بأمان ودون أي مخالفة ترخيص أو نسخ خادم خاص، ثم دمج الحزمة الجديدة (الفئة B) مع اختبارات الوحدة الكاملة والتحقق الثابت النظيف على فرع **`challllllll1`**.
