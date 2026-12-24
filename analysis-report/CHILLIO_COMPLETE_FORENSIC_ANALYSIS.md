# التقرير الهندسي والتصميمي الشامل (Master Forensic Analysis)
## تطبيق Chillio IPTV Smart Player Pro — الإصدار 1.4.0 (Version Code 180)

> **نطاق المهمة:** تحليل وفحص وتوثيق فقط. لم يُعدَّل أو يُحذف أو يُعاد تسمية أي ملف أصلي، ولم تُنفّذ أي عملية Build أو Compile أو Commit أو Push، ولم تُثبّت أي أدوات أو مكتبات إضافية، ولم يُستخدم الإنترنت لجلب معلومات خارجية.
>
> **التقارير الفرعية المرفقة داخل `analysis-report/`:**
> - [`FILE_INVENTORY.md`](./FILE_INVENTORY.md) — الجرد الكامل والبصمات الرقمية SHA-256 والتكرارات
> - [`ANDROID_ARCHITECTURE.md`](./ANDROID_ARCHITECTURE.md) — تفكيك `AndroidManifest.xml` و`splits0.xml` والأذونات والمكوّنات
> - [`CODE_ANALYSIS.md`](./CODE_ANALYSIS.md) — تحليل DEX 1–4 والمعمارية وقواعد البيانات ونقاط النهاية API
> - [`UI_UX_ANALYSIS.md`](./UI_UX_ANALYSIS.md) — الصور والأيقونات والألوان والخطوط والـ Lottie
> - [`SCREEN_MAP.md`](./SCREEN_MAP.md) — خريطة الـ 24 شاشة وحوار المثبتة بالأدلة
> - [`NAVIGATION_FLOW.md`](./NAVIGATION_FLOW.md) — خريطة التنقل وسلوك D-Pad / BackHandler
> - [`DEPENDENCIES.md`](./DEPENDENCIES.md) — جميع المكتبات والاعتماديات (وما ثبت عدم وجوده)
> - [`MISSING_FILES.md`](./MISSING_FILES.md) — تصنيف المتوفر والجزئي والناقص (A/B/C/D)
> - [`REBUILD_FEASIBILITY.md`](./REBUILD_FEASIBILITY.md) — تقييم إمكانية إعادة البناء لـ 10 مجالات
> - [`DESIGN_SPECIFICATION.md`](./DESIGN_SPECIFICATION.md) — وثيقة التصميم المرجعية

---

## 1. ملخص تنفيذي عن التطبيق `[CONFIRMED]`
- **الاسم / الحزمة:** `Chillio IPTV Smart Player Pro` — `app.lumoslabs.chillio` — الإصدار `1.4.0` (`versionCode: 180`)، `minSdk: 24`، `targetSdk: 36`، مبني بـ AGP `9.2.1`.
- **طبيعة التطبيق:** تطبيق **Android TV / Google TV** أصلي (`android.software.leanback=true`, `touchscreen=false`, `LEANBACK_LAUNCHER`) مبني بـ **Jetpack Compose** معمارياً بنمط **Single-Activity** (`MainActivity`).
- **حالة الحزمة الحالية:** تحتوي الحزمة على **Base APK** + **`config.xhdpi`** فقط من أصل **13 ملف Split APK** مذكورة في `manifest.json` (`41,639,906` بايت أصلاً). تنقص ملفات **ABI الأصلية** (`config.armeabi_v7a.apk`) وجميع **ملفات اللغات**. كما وُجدت نسخة **مكررة متداخلة** من Base APK داخل `config.xhdpi/app.lumoslabs.chillio.apk`.
- **أبرز الاكتشافات:**
  - معمارية **Clean Architecture** واضحة (كُشفت من أوصاف `kotlinx.serialization`) مع قاعدتي **Room** كاملتين (18 جدولاً).
  - محرّكا تشغيل فيديو: **Media3 / ExoPlayer** + **libmpv (`is.xyz.mpv.MPVLib`)** (الأخير ينقصه ملف `.so` الأصلي في هذه الحزمة) بالإضافة لتمرير الروابط إلى 5 مشغلات خارجية.
  - لا توجد **أي** ترجمة عربية ولا **أي** خط عربي مدمج رغم دعم `supportsRtl=true` ووجود شعاري **Shahid** و**WATCH IT**.

## 2. جرد جميع الملفات `[CONFIRMED]`
- **المجلدات:** `64` مجلداً (باستثناء `node_modules/.git/analysis-report`).
- **الملفات:** `783` ملفاً بحجم `40,735,106` بايت (`0` غير مقروءة، `3` فارغة 0 بايت: `abc_scrubber_track_mtrl_alpha.9.png`, `media_provider_paramount.png`, `media_provider_peacock.png`).
- **أرشيف `app.lumoslabs.chillio.zip`:** `16,562,620` بايت، `771` عنصراً، سليم CRC بنسبة 100% ومطابق حرفياً للملفات المستخرجة.
- **مجموعات مكررة:** `28` مجموعة متطابقة بـ SHA-256 (أبرزها `icon.png == ic_launcher.png` ونسخة `config.xhdpi/app.lumoslabs.chillio.apk` المطابقة للـ Base APK).
- *(التفاصيل والبصمات في [`FILE_INVENTORY.md`](./FILE_INVENTORY.md).)*

## 3. بنية التطبيق الداخلية `[CONFIRMED]`
- **Activity رئيسية وحيدة:** `app.lumoslabs.chillio.MainActivity` (`singleTask`, Deep Link: `chillio://play`).
- **غلاف حماية:** `com.pairip.application.Application` (`classes2.dex`) يسبق `app.lumoslabs.chillio.ChillioApplication`، إضافة لـ `com.pairip.licensecheck.LicenseActivity`.
- **Content Providers مخصّصة:** `LauncherContentProvider` (`app.lumoslabs.chillio.launcher`) و`TopShelfProvider` (`app.lumoslabs.chillio.topshelf`, عملية `:topshelf`).
- **إعدادات مؤثرة:** `usesCleartextTraffic=true`, `allowBackup=true` (`chillio-prefs.xml` بـ `clientSideEncryption`), `supportsRtl=true`, `extractNativeLibs=false`.
- **ملحوظة إنتاجية:** وجود `androidx.compose.ui.tooling.PreviewActivity` بصفة `exported="true"`.

## 4. التقنيات المستخدمة `[CONFIRMED]`
- **اللغة والواجهة:** Kotlin + Jetpack Compose `1.10.3` + Material3 `1.4.0` + AndroidX TV (`tv-foundation 1.0.0`, `tv-material 1.1.0`) + Navigation Compose `2.9.8` + Coroutines `1.11.0`.
- **التخزين:** Room `2.8.4` (`SQLite 2.6.2`) + DataStore Preferences `1.1.7` + Security Crypto (`EncryptedSharedPreferences`) `1.1.0`.
- **الشبكة والبيانات:** Ktor (OkHttp engine) + OkHttp + Retrofit (إشارات في DEX) + `kotlinx.serialization` + Moshi (`TmdbDateAdapter`) + Apache Commons Net (FTP) + WebDAV (`PROPFIND`).
- **الوسائط والرسوم:** Media3 / ExoPlayer + `is.xyz.mpv.MPVLib` + Coil (2 & 3) + Lottie Compose + ZXing (QR).
- **الخدمات:** RevenueCat + Play Billing `8.3.0` + Play Integrity `1.6.0` + Play App Update `2.1.0` + Firebase (Analytics `23.2.0`, Crashlytics, AppCheck, Sessions, Installations).
- **مكتبات غير مستخدمة/غير موجودة:** Glide, Hilt/Dagger, Koin, Sentry, Bugsnag, Legacy ExoPlayer2, LibVLC المدمج.

## 5. تحليل الكود والمنطق `[CONFIRMED / PARTIAL]`
- **4 ملفات DEX (`v037`):** `classes.dex` (11.1 MB — 11,973 كلاساً، منها **9,057 معتّمة** بـ R8)، `classes2.dex` (48.5 KB — PairIP)، `classes3.dex` (191.6 KB — `j$/time/*` Desugaring)، `classes4.dex` (962.8 KB — 1,107 معتّمة + FTP + `MPVLib`).
- **قواعد البيانات المستخرجة بالكامل (18 جدولاً):**
  - `chillio_media_content.db`: `server`, `server_content`, `iptv_category`, `iptv_content_category`, `iptv_live_stream`, `iptv_video`, `iptv_series`, `iptv_series_episode`, `movies`, `tv_shows`, `seasons`, `episodes`, `file`.
  - `chillio_epg_info.db`: `epg_server`, `epg_source`, `epg_channel`, `epg_channel_displayname`, `epg_program`.
- **مسارات API الخارجية المؤكدة:** خلفية `api.chillio.app` (`v1/accounts/*`, `v1/auth/device-token`, `v1/avatars`, `v1/devices/*`, `v1/family/join-requests/*`, `v1/media/discovery`, `v1/storage/signed-urls`) + TMDB + Trakt + OpenSubtitles + Put.io + MDBList + GitHub + Supabase Avatars + YouTube.
- *(جميع التفاصيل في [`CODE_ANALYSIS.md`](./CODE_ANALYSIS.md).)*

## 6. تحليل التصميم والهوية البصرية `[CONFIRMED]`
- هوية داكنة مصمّمة لشاشات التلفاز (Android TV) مع 3 ثيمات مسمّاة مؤكدة في `classes.dex`: **`Midnight`**, **`Forest`**, **`Lavender Dream`**.
- **صفر** ملفات `layout` مخصّصة — التصميم بالكامل داخل Jetpack Compose.
- جميع الألوان والأبعاد في `resources.arsc` تخص AppCompat الافتراضي، باستثناء خلفية `Theme.Chillio` السوداء (`#FF000000`).

## 7. تحليل الصور والأيقونات `[CONFIRMED]`
- **72 صورة نقطية:** 34 لـ AppCompat/Google و38 للتطبيق (شعارات، 6 أيقونات حسابات، 11 مزوّد بث بينها `shahid` و`watchit` وملفان فارغان لـ `paramount`/`peacock`، 7 شارات تقييم `IMDb`/`RT`/`Metascore`/`TMDB`، `premium_badge.webp`).
- **416 أيقونة XML شعاعية مخصّصة:** 68 أيقونة أساسية (نمط Phosphor) × 6 أوزان (`thin`, `light`, `regular`, `bold`, `fill`, `duotone`) + 7 ملفات مستقلة (منها `sample_avatar.xml`).

## 8. تحليل الألوان والخطوط `[CONFIRMED / STRONGLY SUPPORTED]`
- **ألوان مؤكدة من الأصول:** خلفية `#FF000000`، تدرج كحلي/نيلي للأيقونة والبانر (`#1C1C4C`, `#1C1048`, `#202050`, `#344C70`, `#385070`)، Lottie `#BD10E0` و`#FACD6E`، نص HEX وحيد `#A1D6CA`.
- **ألوان ثابتة من DEX (`const-wide`):** 83 لوناً أبرزها `#FFFFFFFF`, `#FFFF3E6A`, `#FFFFCC00`, `#FFFF3B30`/`#FFFF453A`, `#FF34C759`/`#FF30D158`, `#FF007AFF`/`#FF0A84FF`, `#FFFFD60A`, `#FF8E8E93` (مع تعذّر ربط كل لون بمتغيره الدقيق بسبب R8).
- **الخطوط:** 10 ملفات TTF لعائلتي **Nunito** (`v3.602`) و**Quicksand** (`v3.000`/`v3.006`) بأوزان 5 لكل منهما — **وجميعها لا تدعم العربية (`Arabic=False`)**.

## 9. خريطة جميع الشاشات `[CONFIRMED]`
تم إثبات **24 شاشة ومكوّناً/حواراً رئيسياً** بأدلة نصية وبرمجية مباشرة (منها `GeneralOnboarding`, `WelcomeSetup`, `AddAccount`, `LinkByPhone QR`, `Who's Watching`, `GridAvatarsScreen`, `HomeScreen`, `LiveScreen`, `TVGuide`, `Movies/Shows Discovery`, `Details`, `ContinueWatchingScreen`, `Search`, `Video Player + LivePlayerGuideDrawer`, `Multi-View`, `ExternalPlaybackScreen`, `Settings`, `Account Settings & EPG`, `OpenSubtitles`, `Put.io`, `Trakt`, `Upsell/Paywall`, `Passcode`, `FailureScreen/Update`, `Folders`). *(التفاصيل في [`SCREEN_MAP.md`](./SCREEN_MAP.md).)*

## 10. خريطة التنقل `[STRONGLY SUPPORTED]`
موضّحة بمخطط Mermaid كامل في [`NAVIGATION_FLOW.md`](./NAVIGATION_FLOW.md)، مبنية على `MainActivity` + `chillio://play` + `DrawerSplitView` + `LivePlayerGuideDrawer` + `TVGuide BackHandler`.

## 11. تحليل التفاعلات والحركات `[CONFIRMED / PARTIAL]`
- **مؤكدة:** حركتا Lottie JSON (`Radio_02` 512×512@30fps و`Watchio` 500×500@25fps)، انتقالات Compose `Fade` / `EnterExitTransition`، إدارة تركيز الريموت (`FocusRequester`, `BackHandler`).
- **غير متاحة من التحليل الثابت:** مدة حركات `spring`/`tween` الدقيقة وتأثيرات التركيز/الظل الديناميكية.

## 12. تحليل اللغات والنصوص `[CONFIRMED]`
- إجمالي نصوص `resources.arsc`: **`863` نصاً** (`822` نصاً غير تابع لمكتبات قياسية) + **`13` صيغة جمع (`plurals`)** بالإنجليزية الافتراضية فقط.
- ملفات `splits0.xml` تعرّف **16 لغة** (`de, el, es, fr, it, iw, ja, ko, nb, nl, pl, pt, ru, sv, tr, zh`) و`manifest.json` يضم **10 منها** فقط.
- **اللغة العربية (`ar`): غير موجودة إطلاقاً `[MISSING]`** (لا في `resources.arsc`، ولا في `splits0.xml`، ولا في `manifest.json`، ولا داخل الخطوط).

## 13. تحليل المكتبات والاعتماديات `[CONFIRMED]`
مفصّلة بالكامل في [`DEPENDENCIES.md`](./DEPENDENCIES.md)، مع التمييز الصارم بين الموجود في `META-INF` والمؤكد فعلياً داخل DEX.

## 14. الملفات المتوفرة `[CONFIRMED]`
Base APK + `config.xhdpi` + `AndroidManifest.xml` + `resources.arsc` + 4 DEX + 10 خطوط + 416 أيقونة شعاعية + 36 صورة صالحة + 2 Lottie + `res/xml/*` + `META-INF` + `assets`.

## 15. الملفات الناقصة `[MISSING]`
ملفات الكود المصدري Kotlin/Java، ملفات Gradle، `mapping.txt`، `config.armeabi_v7a.apk` (يحتوي `libmpv.so` و`.so` الأخرى)، 10–16 حزمة لغة، **الترجمة والخط العربي**، ملفات التوقيع، الخلفية السحابية الخاصة، وشعارا Paramount/Peacock الفارغان. *(التصنيف A/B/C/D في [`MISSING_FILES.md`](./MISSING_FILES.md).)*

## 16. العقبات التقنية `[BLOCKED / CONFIRMED]`
1. تعميم **R8** الشديد (`10,164` كلاساً معتّماً) وغياب `mapping.txt`.
2. غياب أدوات Decompilation المتقدمة (`jadx`, `apktool`, `dexdump`, `baksmali`, `java`) في بيئة العمل.
3. فقدان `libmpv.so` بسبب غياب `config.armeabi_v7a.apk`.
4. غياب أي ملفات Layout XML أو ألوان/أبعاد Compose صريحة في `resources.arsc`.
5. حماية Google Play PairIP واعتماد المزامنة السحابية على خلفية `api.chillio.app` الخاصة.

## 17. ما يمكن إعادة بنائه بدقة `[CONFIRMED]`
- مخططا قواعد البيانات المحلية (`chillio_media_content.db` و`chillio_epg_info.db`) بالكامل.
- نظام الأيقونات (مع توفر الأصول الشعاعية الـ 416)، الخطوط اللاتينية (Nunito/Quicksand)، حركات التحميل Lottie، وشارات التقييم.
- قائمة الميزات والإعدادات (`70+` إعداد عام + `75` تفضيل مشغل) وتدفقات Xtream/M3U/FTP/WebDAV/EPG/TMDB/Trakt/OpenSubtitles/QR.

## 18. ما لا يمكن إعادة بنائه حالياً بدقة 100%
- الأبعاد الدقيقة بالـ `dp`/`sp`/`CornerRadius` ومطابقة الألوان الدقيقة لكل مكوّن وثيم دون لقطات شاشة حية.
- الخلفية السحابية المغلقة `api.chillio.app` ونظام الحسابات/العائلة/الاشتراكات الأصلي.
- مشغل `libmpv` مباشرةً من الحزمة الحالية لغياب `libmpv.so` (يُعوَّض بحزمة MPV مستقلة رسمية).

## 19. ما نحتاج إلى جمعه قبل التطوير
1. لقطات شاشة / فيديو قصير من تشغيل التطبيق الأصلي على Android TV (تغطي Home, Live, TVGuide, Movies, Details, Player, Settings, AddAccount, Profiles, Themes).
2. خط عربي متوافق بصرياً مع Nunito/Quicksand (مثل Cairo أو Noto Sans Arabic أو IBM Plex Sans Arabic) + ترجمة عربية (`values-ar`).
3. مفاتيح API مستقلة وجديدة (TMDB, Trakt, OpenSubtitles, Firebase, RevenueCat إن رغبت).
4. مكتبة `libmpv` / `Media3` رسمية مفتوحة المصدر لبيئتي `arm64-v8a` و`armeabi-v7a`.
5. فحص مستودع GitHub (`https://github.com/kyanik010/Chailtv`) بشكل منفصل ومصرّح به قبل الدمج أو المقارنة.

## 20. التوصيات الفنية
1. بناء مشروع **Android TV** نظيف من الصفر بـ **Kotlin + Jetpack Compose TV (`tv-foundation`, `tv-material`) + Material3 + Navigation Compose + Room + DataStore + Ktor + kotlinx.serialization**.
2. اعتماد **Media3/ExoPlayer** كمشغل افتراضي سريع وموثوق، ثم إضافة **libmpv** كمحرّك اختياري ثانٍ عبر حزمة رسمية مستقلة.
3. تصميم واجهة محلية مستقلة لا تعتمد على `api.chillio.app` ولا تتضمن أي مفاتيح أو معرّفات خاصة بـ Chillio أو غلاف PairIP أو `PreviewActivity` المصدّر.
4. إضافة دعم اللغة العربية والـ RTL بالكامل منذ اليوم الأول (`values-ar` + خط عربي مدمج) مع الحفاظ على Nunito/Quicksand للغة الإنجليزية.
5. إزالة ازدواجية Coil (اعتماد Coil 3 فقط) وعدم تضمين ملفات فارغة (استبدال شعارَي Paramount وPeacock).

## 21. المراحل التالية المقترحة (بعد موافقتك الصريحة فقط)
1. **مرحلة التوثيق البصري الديناميكي:** جمع لقطات الشاشة وتحديد مقاسات `dp`/`sp` وألوان الثيمات الثلاثة بدقة.
2. **مرحلة التأسيس المعماري:** إنشاء مشروع Gradle مستقل، طبقة `Room` (18 جدولاً)، `DataStore`/`EncryptedSharedPreferences`، وهيكل Compose TV الأساسي.
3. **مرحلة نواة IPTV وEPG:** تنفيذ Xtream Codes وM3U وXMLTV EPG وربط TMDB/OpenSubtitles/Trakt.
4. **مرحلة المشغل:** دمج Media3/ExoPlayer + `LivePlayerGuideDrawer` + Multi-View + خيار المشغلات الخارجية (+ `libmpv` عند الحاجة).
5. **مرحلة الشاشات والثيمات والتعريب:** تنفيذ جميع الشاشات الـ 24 مع الثيمات الثلاثة والترجمة والخط العربي.
6. **مرحلة الاختبار والتحقق:** اختبار D-Pad والتركيز على محاكي/جهاز Android TV واختبارات الأداء.

---

## الإجابات المباشرة على الأسئلة السبعة الإلزامية

### السؤال الأول: هل نمتلك حالياً ما يكفي لإعادة بناء تصميم Chillio؟
**جزئياً (`نعم للهوية والأصول، لا للتطابق البكسلي الكامل`).** نمتلك الشعارات، 416 أيقونة شعاعية، 10 خطوط، حركتي Lottie، شارات التقييم، وأسماء الثيمات الثلاثة وألوان الأيقونة والبانر وبعض ثوابت ألوان Compose. لكننا لا نمتلك قياسات الـ `dp`/`sp`/`CornerRadius` الدقيقة ولا ربط كل لون بمكوّنه، لذا نحتاج لقطات شاشة حية للتطبيق الأصلي قبل التنفيذ لتحقيق تطابق بصري عالي الدقة.

### السؤال الثاني: هل نمتلك ما يكفي لإعادة بناء جميع وظائفه؟
**نعم لمعظم الوظائف المحلية والتكاملات القياسية، ولا للخلفية السحابية المغلقة.** نمتلك مخطط قواعد البيانات الكامل (18 جدولاً)، جميع نقاط API، ونماذج البيانات، وأكثر من 145 مفتاح إعداد وتفضيل. أما خلفية `api.chillio.app` (المزامنة السحابية، إدارة العائلة، التراخيص الأصلية) وملف `libmpv.so` فغير موجودين ويجب تعويضهما ببديل مستقل/مكتبة رسمية.

### السؤال الثالث: ما أهم الملفات التي ما زلنا نحتاج إليها؟
1. لقطات شاشة/تسجيل فيديو حي لواجهات التطبيق الأصلي (الأهم بصرياً).
2. `config.armeabi_v7a.apk` (وملف `arm64-v8a` إن وُجد) إذا أردنا التحقق من `libmpv.so` والمكتبات الأصلية.
3. ملفات الكود المصدري أو `mapping.txt` (غير متاحة عادةً لتطبيق تجاري، لكن غيابها يفسر الحاجة لإعادة بناء نظيفة).
4. خط عربي وترجمة عربية (`values-ar`) لأن التطبيق الأصلي لا يتضمنهما.
5. شعارا Paramount+ وPeacock لأن ملفيهما الحاليين فارغان (0 بايت).

### السؤال الرابع: ما الشاشات التي تمكنا من تحديدها فعلياً؟
تم إثبات **24 شاشة وحواراً** بدليل مباشر (مفصّلة في [`SCREEN_MAP.md`](./SCREEN_MAP.md)): `General/Beta Onboarding`، `Welcome Setup`، `Add Account`، `Link by Phone (QR)`، `Who's Watching`، `GridAvatarsScreen`، `HomeScreen`، `LiveScreen`، `TVGuide`، `Movies/Shows Discovery`، `Movie/TV Show Details`، `ContinueWatchingScreen`، `Search`، `Video Player + LivePlayerGuideDrawer`، `Multi-View`، `ExternalPlaybackScreen`، `Settings`، `Account Settings & EPG Sources`، `OpenSubtitles Auth`، `Put.io Auth`، `Trakt Auth`، `Upsell/Paywall`، `Passcode Dialog`، `FailureScreen/OutdatedClient/Update`، و`Folders/Custom Section Picker`.

### السؤال الخامس: ما الشاشات التي لا يمكن تحديدها دون تشغيل التطبيق الأصلي؟
- الشكل والتخطيط الدقيق (المسافات، أحجام البطاقات، مواضع الأزرار) لكل الشاشات الـ 24 السابقة.
- أي شاشات فرعية ديناميكية تُبنى من استجابات `api.chillio.app` أو **RevenueCat Paywalls** عن بُعد (`WorkflowScreen` / `CustomerCenter`).
- الشاشات المخفية وراء حالات خاصة مثل `Managed Account` أو `Family Join Requests` أو `Beta Early Build` أو حالات الخطأ النادرة.

### السؤال السادس: هل يمكن بناء مشروع Android مستقل من الصفر اعتماداً على النتائج الحالية؟
**نعم، وبصورة نظيفة وموثّقة تماماً.** لدينا المخطط المعماري الكامل (Jetpack Compose TV + Room 18 جدولاً + Ktor + Media3)، ويبقى تزويدنا بالمواصفات البصرية الحية (لقطات الشاشة) ومفاتيح API الخاصة بك للبدء في مشروع مستقل.

### السؤال السابع: ما الخطة الفنية الأكثر أماناً للوصول إلى نسخة مستقلة تحاكي التطبيق الأصلي؟
اتباع أسلوب **إعادة البناء النظيفة (Clean-Room)**: مشروع Kotlin + Jetpack Compose TV جديد بالكامل، قاعدة بيانات Room مطابقة للمخطط الوظيفي، مشغل Media3/ExoPlayer كخيار أساسي (+ `libmpv` مفتوح المصدر اختيارياً)، حسابات وإعدادات محلية بالكامل (دون الاعتماد على `api.chillio.app` أو مفاتيح Chillio)، دعم RTL واللغة العربية أصلياً، وتنفيذ التصميم استناداً إلى لقطات شاشة التطبيق الأصلي للوصول لأعلى دقة بصرية.

---

## قائمة المراجعة الذاتية لاكتمال التحليل (Self-Audit)
- [x] فحص جميع الملفات الموجودة في بيئة العمل (`783` ملفاً، `64` مجلداً، `0` غير مقروءة، `3` فارغة).
- [x] تسجيل الملفات التي تعذّر فحصها بالكامل (`classes*.dex` تحت R8، غياب `jadx`/`dexdump`، عدم فحص GitHub التزاماً بقاعدة عدم استخدام الإنترنت).
- [x] تحليل جميع ملفات DEX الأربعة (`classes.dex` – `classes4.dex`).
- [x] فحص `AndroidManifest.xml` و`config.xhdpi/AndroidManifest.xml` و`res/xml/*`.
- [x] فحص `resources.arsc` و`config.xhdpi/resources.arsc` واستخراج النصوص واللغات والألوان والخطوط.
- [x] فحص جميع الصور النقطية (72 صورة) والأيقونات الشعاعية (416 أيقونة مخصّصة) وحركتي Lottie.
- [x] حصر المكتبات والاعتماديات وتحديد غير الموجود منها.
- [x] تحديد الشاشات المثبتة (24) ورسم خريطة التنقل.
- [x] حصر الملفات الناقصة (تصنيف A/B/C/D).
- [x] التفريق بين `[CONFIRMED]` و`[STRONGLY SUPPORTED]` و`[UNVERIFIED]` و`[MISSING]` و`[BLOCKED]`.
- [x] حجب كافة مفاتيح Firebase/الإعدادات الحساسة وعدم نشر قيمها.
- [x] بقاء **جميع** الملفات الأصلية دون أي تعديل أو حذف أو إعادة تسمية، وعدم تنفيذ Build أو Compile أو Commit أو Push.
