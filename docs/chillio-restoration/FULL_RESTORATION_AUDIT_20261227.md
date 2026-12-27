# تقرير الفحص والاستعادة الشاملة — Chillio (`kyanik010/Chtv1wk` / `challllllll1`)

## 1. النسخة الاحتياطية وحماية العمل
- **فرع العمل الوحيد:** `challllllll1`
- **الالتزام الأساسي قبل هذه الجولة (HEAD):** `4e1ea83f8e6d7e2d77cd623a7fd161e40684c26f`
- **النسخة الاحتياطية الموجودة مسبقاً:** `backup/challllllll1-before-full-restoration-20261227` (`4e1ea83f8e6d7e2d77cd623a7fd161e40684c26f`) — **لم تُعدّل ولم تُحذف ولم يُنشأ غيرها**.
- **المرجع `kyanik010/Sonixchill`:** `7d0ad963f9f0b5ed0b7cf13ddc588ea6da34da3c` — بقي للقراءة والتحليل فقط دون أي تعديل.

## 2. الاكتشافات الحقيقية والإصلاحات المنفّذة
### أ) استعادة الرسوميات والأيقونات الأصلية المفقودة وعالية الدقة من `Sonixchill`
خلافاً لما ورد في `REMAINING_ISSUES.md` السابق، تبيّن بعد فك `resources.arsc` أن شعاري **Paramount+** و**Peacock** موجودان فعلياً بجميع الكثافات داخل `Sonixchill/res/`:
- **إضافة `media_provider_paramount.png`** (`uk.png` — `600×600`، `9,137 B`)
- **إضافة `media_provider_peacock.png`** (`qX.png` — `600×600`، `5,082 B`)
- **ترقية `chillio_logo.png`** من `1280×768` إلى **`2560×1536`** (`pr.png`، `34,534 B`)
- **ترقية 10 شعارات مزودي بث** (`hbo`, `watchit`, `disney`, `netflix`, `prime`, `showtime`, `shahid`, `apple`, `hulu`) من `200×200` إلى **`600×600`** (`hulu`: `400×400`)
- **ترقية 6 أيقونات حسابات** (`xtream`, `m3u`, `dav`, `ftp`, `putio`, `clp`) من `200×200` إلى **`400×400` / `300×300`**
- إضافة مكوّن **`ChillioMediaProviderStrip`** في `Components.kt` وعرضه في `HomeScreen.kt` شاملاً جميع مزودي البث الـ 11.

### ب) تكاملات البيانات والبحث والترجمة والمزامنة الحقيقية (`:data:metadata`)
بدلاً من الاكتفاء بحفظ مفاتيح API دون استخدام، تم إنشاء `MetadataApiClients.kt` وربطه بـ `OkHttpClient` (دون أي مفاتيح ثابتة أو بيانات وهمية):
- **TMDB API v3:** تفاصيل الفيلم والمسلسل، الخلفيات، التصنيفات، المخرجون، طاقم التمثيل (`Cast`)، العروض الترويجية (`YouTube Trailers`)، والأعمال المشابهة (`Similar`).
- **MDBList API:** جلب تقييمات **IMDb** و**Rotten Tomatoes (Fresh/Rotten)** و**Popcornmeter (Good/Bad)** و**Metascore** وربطها جميعاً بـ `ChillioRatingBadge`.
- **OpenSubtitles REST API v1:** بحث حي عن الترجمات وطلب رابط التحميل المباشر داخل نافذة الترجمات في `PlayerScreen.kt`.
- **Trakt API:** تدفق ربط جهاز حقيقي (`oauth/device/code` و`oauth/device/token`) ومزامنة `Mark as Watched` و`Watchlist` وفصل الحساب في `SettingsScreen.kt` و`VodScreens.kt`.
- **ترقية النسخ الاحتياطي والاستعادة (`BackupPayload v2`):** حفظ واستعادة `profiles` كاملة (المعرّف، الاسم، المفتاح الرمزي، تجزئة PIN)، `accountTemplates`، `watchStates`، `favorites`، `customFolders`، و`preferences`.

### ج) استعادة جسر MPV الحقيقي (`:core:player-mpv`) مع الالتزام التام بالتراخيص
- فحص `Sonixchill/lib/arm64-v8a/`:
  - جميع مكتبات `arm64-v8a` من نوع `ELF64 aarch64` ومتوافقة مع **16 KB page size (`0x4000`)**.
  - `libplayer.so` يصدّر رموز JNI القياسية **`is.xyz.mpv.MPVLib`** (مبنية بـ Clang 21.0.0).
  - `libavcodec.so` يحتوي `enable-gpl` و`enable-version3` و`x264` (**رخصة GPLv3**).
- تم استبدال الـ Stub في `OptionalMpvPlayerEngine.kt` بـ **`is.xyz.mpv.MPVLib` + محرك `VideoPlayerEngine` كامل** يتحقق ديناميكياً من وجود `libmpv.so` و`libplayer.so` ويسقط بأمان إلى **Media3** عند غيابهما، دون نسخ ملفات `.so` مرخصة بـ GPLv3.

### د) ترقيات المشغل والإعدادات والتفاصيل والاختبارات
- إضافة **تأخير مزامنة الصوت (`audioDelayMs`)** داخل حوار الصوت في `PlayerScreen.kt` وفي `SettingsScreen.kt`.
- إضافة اختيار **مهلة الحلقة التالية**، **لغة OpenSubtitles**، **الترتيب الافتراضي للمكتبة**، وشارات حالة مفاتيح API (`مُفعّل` / `غير مُعدّ`).
- إضافة اختبارات **`MetadataApiClientsTest.kt`** (5 اختبارات تشمل TMDB/MDBList/OpenSubtitles/Trakt/Backup v2) و**`OptionalMpvPlayerEngineTest.kt`**.
- إزالة 3 مفاتيح ترجمة مكررة (`settings_autoplay_next`, `details_cast`, `details_similar`) وضبط تطابق تام: **301 EN / 301 AR**.

## 3. التحقق والقيود البيئية (شفافية كاملة)
- **نجح فعلياً داخل هذه البيئة:**
  - `XML` well-formedness: **220 / 220** ملفاً دون أخطاء.
  - تطابق مفاتيح الترجمة EN/AR ومحددات الصيغة: **301 / 301** (0 مفقود، 0 مكرر).
  - مراجع الموارد (`R/DsR.drawable/string/raw`) عبر **51** ملف `.kt`: **0** مراجع مفقودة.
  - فحص `imports` في جميع الملفات المعدّلة: **0** imports مفقودة.
  - فحص ملفات `.so` المحظورة: **0** ملفات `.so` داخل `android-app/`.
  - فحص الأسرار والمفاتيح الثابتة: **0** نتائج.
  - سلامة جميع ملفات PNG في `drawable-nodpi`: جميعها صالحة وغير فارغة.
- **غير متاح داخل هذه البيئة (يتطلب تشغيلاً خارج الحاوية):**
  - **JDK / Gradle / Android SDK** غير مثبّتة هنا، لذا لم يُنفّذ `assembleDebug` / `assembleRelease` / `bundleRelease` / `lintDebug` / `testDebugUnitTest` محلياً.
  - **بيانات اعتماد `git push` لـ GitHub** غير متوفرة في البيئة، لذا حُفظ الالتزام محلياً على `challllllll1` وصُدّر ملف `.bundle` و`.patch`.
  - **خدمات تحتاج مفاتيح خارجية أو Backend من المستخدم:** TMDB, MDBList, OpenSubtitles, Trakt, Put.io, ChillLink, RevenueCat/Google Play Billing.
