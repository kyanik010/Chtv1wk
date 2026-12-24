# تقرير استعادة التصميم الأصلي — Chillio IPTV Smart Player Pro 1.4.0

> **تاريخ التنفيذ:** 2026-12-24
> **الفرع المستهدف:** `challllllll1`
> **Commit المرجعي قبل التعديل:** `ee21d5e79491cbc69ef4db7d9d9965de63fc03a0`
> **الفرع الاحتياطي المُنشأ:** `backup-before-restoration-ee21d5e` (محلياً على `ee21d5e`)
> **المصدر الحاكم:** ملفات التطبيق الأصلي في بيئة العمل (`app.lumoslabs.chillio.zip`، `Chillio1.zip`، `classes.dex`–`classes4.dex`، `resources.arsc`، `res/`، `config.xhdpi/`، و`analysis-report/`)

---

## 1. ملخص التصحيح الجوهري (NovaStream مقابل Chillio الأصلي)

| العنصر | ما كان موجوداً في NovaStream (`ee21d5e`) | ما ثبت من بايت كود وموارد Chillio 1.4.0 | ما تم تنفيذه |
|---|---|---|---|
| **نظام التنقل الرئيسي** | `NavigationRail` جانبي دائم (Material 3) | **شريط تبويب علوي (`HomeScreen back to top bar`, `TabBarLayoutPreference`: `Live / Movies / Shows / TV Guide`)** + أيقونات Search / Profile / Settings + `DrawerSplitView` قابل للطي | إزالة `NavigationRail` بالكامل وبناء `ChillioTopTabBar` الزجاجي (`#1AFFFFFF`) مع `TabBarLayoutPreference` + `ChillioDrawerSplitView` |
| **خلفية التطبيق والنافذة** | `#FF0A0E17` + تدرج نيلي/بنفسجي مبتكر | `Theme.Chillio` = **`#FF000000` (أسود نقي)** (`resources.arsc`) | ضبط `themes.xml` و`ChillioBackground` على `#FF000000` النقي وألوان الثيم الفعلية فقط |
| **نظام الثيمات** | 3 ثيمات بألوان مخترعة | **11 ثيماً فعلياً** في الكلاس `Ljs;` مع mapping مؤكّد بـ `packed-switch` في `classes.dex` | استعادة جميع الثيمات الـ **11** بنفس القيم الست عشرية حرفياً مع جعل **`BLURISH` (`Ljs;.w`)** الافتراضي |
| **مكتبة الأيقونات** | أيقونات `Material Icons Extended` عامة | **73 قاعدة أيقونة مخصّصة (Phosphor + Standalone)** في `res/drawable/*.xml` (AXML ثنائية) | فك ترميز **210 ملف Vector XML نصي نظيف** من AXML (`bad=0`, `attribute_issues=0`) وربطها بالواجهات |
| **الأصول البصرية والشعارات** | شعار `NovaStreamLogo` مبتكر + `tv_banner.xml` عام | `chillio_logo.png`، `ic_launcher.png`، `app_banner.png`، `account_*.png` (6)، `rating_*.png` (7)، `media_provider_*.png` (9 غير فارغة)، `premium_badge.webp`، `loading_animation*.json` (2) | استعادة **24 صورة غير فارغة** + `mipmap-*` + **2 Lottie JSON** (تجاهل الصورتين الفارغتين 0 بايت: `paramount`, `peacock`) |
| **الروابط العميقة (Deep Links)** | `novastream://play` فقط | `chillio://play` | دعم **`chillio://play`** بجانب `novastream://play` |
| **النصوص والهوية** | نصوص عامة باسم `NovaStream` | 862 سلسلة نصية داخل `resources.arsc` (`home_*`, `live_section_*`, `section_*`, `general_onboarding_*`, `who_watching_*`, `upsell_*`…) | مطابقة 214 مفتاحاً متكافئاً بالكامل في `values/strings.xml` و`values-ar/strings.xml` |

---

## 2. الثيمات الـ 11 المستخرجة بدقة من `classes.dex` (`Ljs;`)

تم تأكيد الترتيب عبر فك جدول `packed-switch` داخل `Ljs; method[4]` (الأساس `0x08` والإزاحات `38,35,32,29,26,23,20,17,14,11,8`):

| # | Enum (`Ljs;`) | الاسم المعروض | كلاس الألوان | Primary | Text | Background | Danger | Success | Info / Secondary |
|---:|---|---|---|---|---|---|---|---|---|
| 0 | `LUMINARA` | Luminara | `Lin4;` | `#FFF3E8D7` | `#FFFFFFFF` | `#FF4A4E69` | `#FFE07A5F` | `#FF81C995` | `#FF89B0AE` |
| 1 | `SYSTEM_DARK` | System Dark | `Lil7;` | `#FF565555` | `#FFFFFFFF` | `#FF1D1D1D` | `#FFFF3B30` | `#FF34C759` | `#FF007AFF` |
| 2 | `MIDNIGHT` | Midnight | `Ljz4;` | `#FF0A84FF` | `#FFFFFFFF` | `#FF000000` | `#FFFF453A` | `#FF30D158` | `#FF0A84FF` |
| 3 | **`BLURISH` (الافتراضي `Ljs;.w`)** | Blurish | `Lub0;` | `#FFE0E0E0` | `#FFFFFFFF` | `#FF000000` | `#FFFF3B30` | `#FF34C759` | `#FF007AFF` |
| 4 | `ORIGINAL` | Chillio Original | `Lf31;` | `#FFA8CD9F` | `#FFE0E4DD` | `#FF2F3E46` | `#FFDA8B84` | `#FF84A98C` | `#FF6FA3E1` |
| 5 | `ORIGINAL_LIGHT` | Chillio Original Light | `Lg31;` | `#FFA8CD9F` | `#FFFFFFFF` | `#FF5B6B73` | `#FFE8A09A` | `#FFA0D2B5` | `#FFA2C5E8` |
| 6 | `WATCHIO` | Watchio | `Lpo8;` | `#FFFACD6E` | `#FFFFFFFF` | `#FF191A1F` | `#FFFF7A5B` | `#FF5BFFCC` | `#FF5B8EFF` |
| 7 | `LAVENDER_DREAM` | Lavender Dream | `Lf64;` | `#FFAC92B4` | `#FFFFFFFF` | `#FF3A3541` | `#FFFF7A5B` | `#FF5BFFCC` | `#FF5B8EFF` |
| 8 | `FOREST` | Forest | `Lf33;` | `#FF574635` | `#FFEBD9C6` | `#FF1B1712` | `#FFCC4141` | `#FF4EAB76` | `#FF3078B0` |
| 9 | `BAMBOO` | Bamboo | `Lz60;` | `#FFF0B954` | `#FFFFFEF7` | `#FF2D5C8B` | `#FFFF7B5C` | `#FF7DBE6A` | `#FF5BC4E8` |
| 10 | `GOLDMEMBER` | Goldmember | `Lv83;` | `#FF918253` | `#FFFFFFFF` | `#FF0B0A07` | `#FFC04B4B` | `#FF4E8B5C` | `#FF557B95` |

- **لون الأسطح الزجاجية المشترك:** `#1AFFFFFF` (10% أبيض) — مثبت في جميع الثيمات.
- **ألوان التمييز الثابتة في `classes.dex`:** `#FFFF3E6A` (الوردي/المفضلة، 13 مرجعاً)، `#FFFFCC00` (الذهبي/التقييم، 12 مرجعاً).

---

## 3. الأصول والخطوط المستعادة

- **الخطوط:** `Nunito` (`v3.602`، 5 أوزان) و`Quicksand` (`v3.000`/`v3.006`، 5 أوزان) — موجودة مسبقاً في `core/designsystem/src/main/res/font/`. ونظراً لاحتواء الخطوط الـ 10 الأصلية على **0 محرف عربي**، تم الإبقاء على `IBM Plex Sans Arabic` (SIL OFL 1.1) للعربية فقط.
- **الأيقونات الشعاعية (`core/designsystem/src/main/res/drawable/`):** **210 ملف Vector XML** مُفكَّك من Binary AXML (`regular`, `bold`, `fill`, ومجموعة الأيقونات المستقلة بما فيها `ic_search`, `ic_settings`, `ic_channel_placeholder`, `ic_chevron_down`, `ic_confetti_star`, `sample_avatar`). فحص `ElementTree` والسمات: `bad=0`, `attribute_issues=0`.
- **الصور النقطية (`drawable-nodpi/` + `app/src/main/res/mipmap-*/`):**
  - `chillio_logo.png`, `premium_badge.webp`
  - `account_xtream.png`, `account_m3u.png`, `account_dav.png`, `account_ftp.png`, `account_putio.png`, `account_clp.png`
  - `rating_imdb.png`, `rating_metascore.png`, `rating_rottentomatoes_fresh.png`, `rating_rottentomatoes_rotten.png`, `rating_rottentomatoes_popcorn_good.png`, `rating_rottentomatoes_popcorn_bad.png`, `rating_tmdb.png`
  - 9 شعارات `media_provider_*.png` غير فارغة (`apple`, `disney`, `hbo`, `hulu`, `netflix`, `prime`, `shahid`, `showtime`, `watchit`) — استُثنيت الصورتان الفارغتان 0 بايت (`paramount`, `peacock`).
  - `ic_launcher.png`, `ic_launcher_round.png`, `app_banner.png` لجميع الكثافات (`mdpi`–`xxxhdpi`).
- **الرسوم المتحركة (`res/raw/`):** `loading_animation.json` و`loading_animation_watchio.json`.
- **ملاحظة ترخيص وعلامات تجارية:** أُعيد استخدام الأصول البصرية الأصلية تنفيذاً صريحاً لطلب الاستعادة البصرية. قبل أي نشر تجاري عام، يجب مراجعة حقوق العلامات التجارية للجهات الخارجية (`chillio_logo`, `media_provider_*`, `rating_*`).

---

## 4. الحفاظ على محرك NovaStream وربط الواجهات

لم يُحذف أو يُعاد كتابة أي جزء من طبقة البيانات والمحرك:
- `core:database` (قاعدتا Room بـ 18 جدولاً) — **بدون تعديل**
- `core:datastore` (تشفير Android Keystore + DataStore) — **بدون تعديل**
- `core:network` (Xtream Codes, M3U/M3U8, XMLTV, WebDAV, FTP) — **بدون تعديل**
- `core:player-api`, `core:player-media3`, `core:player-mpv` — **بدون تعديل**
- `data:accounts`, `data:epg`, `data:metadata`, `data:profiles` — **بدون تعديل**
- `feature:player/PlayerScreen.kt` (837 سطراً — Media3 + LivePlayerGuideDrawer + Multi-View + الإيماءات) — **تم الحفاظ على المحرك بالكامل** واستُبدلت جميع أيقونات Material الافتراضية بأيقونات **Chillio Phosphor المفكّكة (15 مرجعاً)** وأزرار `#1AFFFFFF` الزجاجية في Commit `f2de895` (`Icons.Rounded` المتبقية في التطبيق كله = **0**).

---

## 5. الملفات البرمجية المعدّلة

| الملف | نوع التعديل |
|---|---|
| `app/src/main/res/values/themes.xml` | ضبط خلفية النافذة وشريطي الحالة والتنقل إلى `@android:color/black` |
| `app/src/main/AndroidManifest.xml` | استخدام `@mipmap/app_banner` وإضافة `chillio://play` بجانب `novastream://play` |
| `app/src/main/res/mipmap-*/{ic_launcher,ic_launcher_round,app_banner}.png` | استعادة الأيقونة والبانر الأصليين وإزالة overrides `mipmap-anydpi-v26` و`tv_banner.xml` |
| `core/model/src/main/kotlin/dev/novastream/core/model/Models.kt` | إضافة الثيمات الـ 11 (`AppTheme`) + `HomeTabId` + `TabBarLayoutPreference` + `PosterLayoutPreference` + `MediaDetailsStylePreference` + `autoSelectProfileId` |
| `core/designsystem/src/main/kotlin/dev/novastream/core/designsystem/Theme.kt` | استبدال الألوان الـ 3 بالثيمات الـ 11 المؤكدة من `classes.dex` مع خطوط `Quicksand`/`Nunito`/`IBM Plex Sans Arabic` |
| `core/designsystem/src/main/kotlin/dev/novastream/core/designsystem/Components.kt` | بناء `ChillioTopTabBar`, `ChillioDrawerSplitView`, `ChillioBrandLogo`, `ChillioFocusCard`, `ChillioGlassPill`, `ChillioRatingBadge`, `ChillioAccountIcon`, `ChillioPremiumBadge`, `ChillioPlaceholderBox` |
| `core/designsystem/src/main/res/values/strings.xml` + `values-ar/strings.xml` | توسيع ومطابقة 214 مفتاحاً نصياً (EN + AR RTL) |
| `app/src/main/kotlin/dev/novastream/iptv/MainActivity.kt` | إزالة `NavigationRail` وبناء `ChillioAppShell` بـ `ChillioTopTabBar` وتبديل `Fade` |
| `feature/onboarding/.../OnboardingScreens.kt` | `General Onboarding` (3 بطاقات + QR) + `Add Account` بأيقونات `account_*.png` والمجموعات الأصلية + إصلاح ترتيب معاملات `refreshFromXmltv` |
| `feature/profiles/.../ProfilesScreen.kt` | `Who's Watching?` + `GridAvatarsScreen` modal + `Auto Select` + `Passcode` مع عدّاد المحاولات |
| `feature/home/.../HomeScreen.kt` | Hero Banner + صفوف الأقسام الأصلية + `Continue Watching` مع حوار المتابعة/البدء من جديد + `Welcome Setup` |
| `feature/live/.../LiveScreen.kt` | `ChillioDrawerSplitView` قابل للطي + `All Live Streams` / `4K HDR` / `Favorites` / فئات IPTV |
| `feature/epg/.../EpgScreen.kt` | `TV Guide` مع بطاقة المعاينة العلوية + جدول زمني + `BackHandler` |
| `feature/vod/.../VodScreens.kt` | `All Movies`/`All Shows` + `PosterLayoutPreference` + `Movie/Series Details` بشارات التقييم و`ExternalPlaybackDialog` |
| `feature/search/.../SearchScreen.kt` | أيقونة `ic_search` الأصلية وأقسام `Live / Movies / TV Shows / Now Playing` |
| `feature/settings/.../SettingsScreen.kt` | جميع الثيمات الـ 11 + محرّر `Tab Layout` + `Poster Layout` + `Details Style` + `OpenSubtitles / Trakt / Put.io` + `Premium / Upsell` + `Updates` + `Folders` + `Backup` |

---

## 6. حالة الشاشات الـ 26 المطلوبة

| # | الشاشة / الحوار | الحالة الفعلية |
|---|---|---|
| 1 | Onboarding | مُنفّذ ومربوط |
| 2 | Welcome Setup | مُنفّذ ومربوط (`HomeScreen` عند غياب الحسابات) |
| 3 | Add Account | مُنفّذ ومربوط بـ `AccountRepository` |
| 4 | QR Linking | مُنفّذ محلياً بـ `ZXing` (بدون خادم `account.chillio.app`) |
| 5 | Profiles (`Who's Watching?`) | مُنفّذ ومربوط بـ `ProfileRepository` |
| 6 | Grid Avatars | مُنفّذ (نافذة اختيار صور رمزية بألوان الثيم) |
| 7 | Home | مُنفّذ بـ Hero + صفوف الأقسام الأصلية |
| 8 | Live TV + `DrawerSplitView` | مُنفّذ ومربوط بـ `AccountRepository` |
| 9 | TV Guide / EPG | مُنفّذ مع بطاقة المعاينة و`BackHandler` |
| 10 | Movies | مُنفّذ ومربوط مع الفرز والفلاتر و`PosterLayoutPreference` |
| 11 | TV Shows | مُنفّذ ومربوط مع الفرز والفلاتر و`PosterLayoutPreference` |
| 12 | Movie Details | مُنفّذ بـ `Immersive` / `Compact` + `rating_*.png` |
| 13 | Series Details | مُنفّذ مع المواسم والحلقات والمفضلة |
| 14 | Continue Watching | مُنفّذ مع شريط التقدم وحوار Resume / Start Over |
| 15 | Search | مُنفّذ بأقسام `Live / Movies / TV Shows / Now Playing` |
| 16 | Video Player | محفوظ بالكامل من `feature:player` |
| 17 | Live Player Guide Drawer | محفوظ ومربوط داخل `feature:player` |
| 18 | Multi-View | محفوظ ومربوط داخل `feature:player` |
| 19 | External Playback | مُنفّذ (`VLC / MX Player / Just Player / mpv-android`) |
| 20 | Settings (11 Themes + Tab Layout + Poster Layout) | مُنفّذ ومربوط بـ `ProfileRepository` |
| 21 | Account Settings | مُنفّذ (مزامنة / EPG / حذف) |
| 22 | EPG Sources | مُنفّذ ومربوط بـ `EpgRepository` |
| 23 | Authentication Dialogs (`OpenSubtitles / Trakt / Put.io`) | واجهة حوار محلية صريحة (لا خادم سحابي مربوط) |
| 24 | Premium / Upsell | واجهة عرض باستخدام `premium_badge.webp` (بدون RevenueCat billing) |
| 25 | Passcode | مُنفّذ مع عدّاد المحاولات والتحقق المشفّر |
| 26 | Update / Failure Screens + Custom Folders | `Updates` و`Custom Folders` مُنفّذة؛ `ErrorStateView` جاهز للأخطاء |

---

## 7. العناصر غير المحسومة (تحتاج تشغيل التطبيق الأصلي)

بسبب تعتيم R8 وعدم وجود تخطيطات XML مخصّصة داخل الـ APK الأصلي:
1. **الأبعاد الدقيقة بالبكسل/`dp` و`sp` و`CornerRadius` و`Elevation`:** غير موجودة في `resources.arsc`؛ القيم الحالية تقديرات متوازنة لشاشات Android TV (10-foot UI) والجوال الأفقي ويجب ضبطها بعد المقارنة البصرية الفعلية.
2. **منحنيات ومدة الحركات (`spring`/`tween`) ومقدار `scale on focus` الدقيق:** غير مثبتة من البايت كود الثابت.
3. **الترتيب البصري الدقيق لبعض الصفوف الداخلية داخل `MovieDetails` و`Settings` و`VideoPlayer`:** مبني على النصوص المؤكدة و`SCREEN_MAP.md` وليس على لقطات شاشة فعلية.

---

## 8. التحقق الساكن المُنفّذ فعلياً وحدود البيئة (شفافية كاملة)

### أ. فحوصات نُفِّذت ونجحت فعلياً في هذه البيئة
- فك ترميز **210 ملف Vector XML** من Binary AXML: `bad=0`, `attribute_issues=0`.
- تدقيق مراجع `R.drawable.*` و`DsR.drawable.*` عبر كل ملفات Kotlin: **`missing=0`**.
- تدقيق مراجع `R.string.*` و`DsR.string.*` في `values/strings.xml` و`values-ar/strings.xml`: **`missing=0` (214/214)**.
- تدقيق توازن الأقواس `{}` و`()` عبر جميع ملفات Kotlin الـ 13 المعدّلة/المفحوصة: **PASS**.
- تدقيق صحة XML لكل من `AndroidManifest.xml`, `themes.xml`, `strings.xml` (EN/AR): **PASS**.
- تدقيق إزالة ويدجت `NavigationRail` الفعلي من `MainActivity.kt` واعتماد `ChillioTopTabBar`: **PASS**.
- تدقيق إصلاح خطأ معامل `LiveScreen` (`"4K"` بدل `"__4K__"`) ومعاملات `EpgRepository.refreshFromXmltv(serverId, url)`: **PASS**.

### ب. فحوصات **لم تُنفَّذ فعلياً** لعدم توفر الأدوات في هذه الحاوية (`java`, `javac`, `gradle`, `sdkmanager`, `adb`, `emulator`, `jadx`, `apktool`, `aapt2` غير مثبّتة)
- **`NOT_EXECUTED_NO_SDK`:** بناء `./gradlew assembleDebug assembleRelease lintDebug check`.
- **`NOT_EXECUTED_NO_EMULATOR`:** تشغيل APK الأصلي وAPK المعاد بناؤه، والتقاط صور الشاشات المتقابلة.
- **`NOT_EXECUTED_NO_SCREENSHOTS`:** حساب نسب التطابق البصري بالبكسل (ممنوع وضع أرقام تقديرية وهمية).

### ج. أوامر البناء والمقارنة البصرية للتشغيل في بيئة Android SDK / CI
```bash
cd android-app
./gradlew lintDebug check assembleDebug assembleRelease bundleRelease
./scripts/verify_native_abis.sh app/build/outputs/apk/release/*.apk
```
وبعد التثبيت على جهاز/محاكي Android TV + جوال أفقي:
```bash
adb exec-out screencap -p > orig_home.png   # على التطبيق الأصلي
adb exec-out screencap -p > rebuilt_home.png # على النسخة الجديدة
```
