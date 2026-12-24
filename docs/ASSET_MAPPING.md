# خريطة تدقيق وجرد الموارد (Asset Mapping) — المرحلة الأولى (Gate 1)

> **المستودع المصدر:** `https://github.com/kyanik010/Chtv1wk`
> **الفرع:** `challllllll1`
> **Commit Hash:** `554bfff1f8da1ad1b162d61cfbe7f7eb1140cd15`
> **تاريخ التدقيق:** 2026-12-24
> **نطاق العملية:** تدقيق وجرد وتوثيق قراءة فقط (Read-Only). لم يُعدَّل أو يُحذف أو يُعاد تسمية أي ملف أصلي داخل المستودع، ولم يُفك ضغط أي أرشيف على القرص.

---

## 1. ملخص التدقيق الإجمالي وتصحيح التباينات مع التقارير السابقة

| البند | القيمة الفعلية على القرص (`challllllll1`) | ما ورد في `analysis-report/` القديم | الملاحظة الهندسية |
|---|---:|---:|---|
| إجمالي الملفات (باستثناء `.git`) | **693 ملفاً** (`158,012,059` بايت) | 783 ملفاً (`40,735,106` بايت) | لقطة التحليل القديمة أُخذت قبل إضافة `config.armeabi_v7a/` و`lib/` واللغات الـ 10 و`Chillio1.zip` وبعدها تقلّصت ملفات `res/` المستخرجة |
| مجلد `analysis-report/` | **11 ملفاً** (`104,951` بايت) | `CHILLIO_COMPLETE_FORENSIC_ANALYSIS.md` + 10 تقارير فرعية | مكتمل بالكامل وتمت مراجعة جميع الملفات الـ 11 |
| ملف `AndroidManifest.xml` في الجذر | **1,184 بايت** (`b9c445e1...`) — **مطابق لـ `config.armeabi_v7a/AndroidManifest.xml`** | 21,612 بايت (`3e8dcfed...`) — مانيفست Base APK | المانيفست الكامل (21,612 B) محفوظ **داخل** `app.lumoslabs.chillio.zip` و`config.xhdpi/app.lumoslabs.chillio.apk` وليس في الجذر |
| مجلد `res/` المستخرج على القرص | **383 ملفاً** (`anim`: 16، `color`: 7، `color-v23`: 7، `drawable`: 353) | 551 ملفاً | 168 ملفاً (منها `font/`، `raw/`، `drawable-xxxhdpi-v4/`، `mipmap-*/`، `xml/`، و111 ملفاً من `drawable/`) غير مستخرجة في الجذر، لكنها موجودة **سليمة بالكامل** داخل `app.lumoslabs.chillio.zip` و`config.xhdpi/app.lumoslabs.chillio.apk` |
| صيغة ملفات `res/**/*.xml` داخل الأرشيف | **521 ملف AXML ثنائي** (`03 00 08 00`) و**0 نصية** | AXML | لا يمكن نسخها مباشرةً إلى مشروع Gradle دون فك ترميز إلى XML نصي أو استبدالها بأيقونات شعاعية نصية نظيفة مرخّصة |
| ملفات `.so` الأصلية (`armeabi-v7a`) | **12 مكتبة × 3 نسخ متطابقة** (`31,944,528` بايت للنسخة الواحدة) | مفقودة في اللقطة القديمة | موجودة في `<root>/` و`lib/armeabi-v7a/` و`config.armeabi_v7a/lib/armeabi-v7a/` — **جميعها ARM32 (ELF32 `EM_ARM`) فقط** |
| حزم اللغات `config.*` | **10 مجلدات** (`de, es, fr, it, ja, ko, pt, ru, tr, zh`) | مفقودة في اللقطة القديمة | متوفرة الآن على القرص. **لا توجد حزمة لغة عربية (`config.ar`)** |
| الملفات الفارغة (`0` بايت) | **3 ملفات** | 3 ملفات | مؤكدة بالبصمة `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855` |
| مجموعات التكرار بـ SHA-256 | **36 مجموعة مكررة** | 28 مجموعة | ازدادت بسبب النسخ الثلاثية للـ `.so` والمانيفست المكرر |
| قواعد البيانات الموثّقة (`CODE_ANALYSIS.md`) | `chillio_media_content.db` (13 جدولاً) + `chillio_epg_info.db` (5 جداول) | 18 جدولاً إجمالاً | مطابقة لما ورد في متطلبات المشروع |
| الشاشات الموثّقة (`SCREEN_MAP.md`) | **24 شاشة وحواراً** | 24 شاشة وحواراً | مطابقة |

### توزيع المجلدات العليا على القرص (693 ملفاً)

| المسار | عدد الملفات | الحجم (بايت) | التصنيف | القرار |
|---|---:|---:|---|---|
| `<root>` | 54 | 83,956,201 | أرشيفات + DEX + `.so` مكررة + `properties` + ملفات قالب ويب | **عدم نقل** (مرجع فقط) |
| `META-INF/` | 118 | 72,786 | إصدارات وتراخيص المكتبات الأصلية | **عدم نقل** (يُدار عبر Gradle/Maven) |
| `analysis-report/` | 11 | 104,951 | تقارير التحليل الـ 11 | **إبقاء في مكانه** كمرجع |
| `assets/` | 3 | 160,913 | `PublicSuffixDatabase.list` + `baseline.prof*` | **عدم نقل** (يُولَّد تلقائياً أو من المكتبات) |
| `config.armeabi_v7a/` | 14 | 31,945,744 | 12 مكتبة `.so` (ARM32) + Manifest + stamp | **عدم نقل يدوي** (انظر القسم 6) |
| `config.{de,es,fr,it,ja,ko,pt,ru,tr,zh}/` | 30 | 853,628 | 10 حزم لغة `resources.arsc` + Manifest + stamp | **عدم نقل** (التركيز في النسخة النظيفة على EN + AR RTL) |
| `config.xhdpi/` | 57 | 8,559,370 | صور التطبيق + AppCompat + APK مكرر + Manifest + arsc | **انتقائي مع بدائل قانونية** (انظر القسم 4) |
| `kotlin/` | 8 | 53,396 | `*.kotlin_builtins` | **عدم نقل** (تُولَّد من Kotlin stdlib) |
| `lib/` | 12 | 31,944,528 | نسخة ثانية متطابقة من مكتبات ARM32 الـ 12 | **عدم نقل** (مكرر) |
| `res/` | 383 | 370,240 | موارد Android المستخرجة جزئياً (AXML) | **استبدال/نقل نظيف من المصدر المرخّص** (انظر الأقسام 3–5) |
| `src/` | 3 | 298 | ملفات قالب ويب AI Studio (ليست من التطبيق) | **عدم نقل** |

---

## 2. الأرشيفات المضغوطة وملفات البايت كود والملفات المستبعدة أمنياً

| المسار الأصلي | الحجم (بايت) | SHA-256 | الحالة | الوجهة في `android-app/` | السبب |
|---|---:|---|---|---|---|
| `Chillio1.zip` | 23,018,898 | `0f655bb6de75c6bdcb3a3a6c718b503bed4410021e4a555678f6e215eac2d9cb` | أرشيف مرجعي (759 عنصراً، يحوي Base + `config.armeabi_v7a` + 10 لغات + `config.xhdpi`) | **لا يُنقل** | مرجع أصلي محفوظ كما هو دون فك ضغط |
| `app.lumoslabs.chillio.zip` | 16,562,620 | `4aa383b00f5ec65b8e528fbcbc8d1afa3d1991d82a1eca6bcb98a2f930bf90db` | أرشيف مرجعي (771 عنصراً، يحوي كامل `res/` الـ 551 + `config.xhdpi` + Base Manifest 21,612 B) | **لا يُنقل** | مرجع أصلي محفوظ كما هو دون فك ضغط |
| `config.xhdpi/app.lumoslabs.chillio.apk` | 8,420,878 | `cf5bbe4d9fa9625f4a33f8c9a3911636d18c41de759a1f290771e28ef1fec82a` | **مكرر متداخل** (712 عنصراً مطابقة لـ Base APK) | **لا يُنقل** | نسخة APK مكررة غير مطلوبة |
| `AndroidManifest.xml` (الجذر) | 1,184 | `b9c445e164c6c617acb92a86c2138d42722b894c6d77ef5c53d037f15b9c98fd` | **مكرر** لـ `config.armeabi_v7a/AndroidManifest.xml` (AXML) | **يُعاد بناؤه نظيفاً** → `app/src/main/AndroidManifest.xml` | بناء Manifest موحّد (Mobile + Leanback `required="false"`) بدون PairIP أو `PreviewActivity` |
| `config.xhdpi/AndroidManifest.xml` | 1,180 | `f98353e4744ad9e955a1b5b3662152c0b628ba3bb5b42bad637b61bec31ec861` | Split Manifest (AXML) | **لا يُنقل** | غير مطلوب في مشروع Gradle |
| `config.xhdpi/resources.arsc` | 16,308 | `648407c3f7cfee293b55470c636692541888d11c63a818f578d4930403510f34` | جدول موارد ثنائي | **لا يُنقل** | يُولَّد بواسطة AGP/aapt2 |
| `resources.arsc` (داخل `app.lumoslabs.chillio.zip`) | 209,184 | `e0fd31b48c2c89f55aaf2b648b76abdf95bd416279b94142d722b2da981b856d` | جدول موارد ثنائي (يحوي مفاتيح Firebase محجوبة) | **لا يُنقل** | يُعاد إنشاء النصوص نظيفاً في `values/strings.xml` + `values-ar/strings.xml` |
| `classes.dex` | 11,109,088 | `e05a6e5752199b42a61b7a04063fef8a902be73646aa41aebc5b0d1901987fdd` | بايت كود معتّم (R8) | **لا يُنقل** | تنفيذ نظيف (Clean-Room) من الصفر بـ Kotlin |
| `classes2.dex` | 48,564 | `bab83aff9e3a6d3a9d60de4660e31b8487f7b92cad14908cdaf3f1234c6c1cce` | غلاف حماية **PairIP (`com.pairip.*`)** | **ممنوع النقل** | انتهاك صريح لقواعد Clean-Room |
| `classes3.dex` | 191,672 | `c30daf2e4df0f5c97ddd79bd7eebdf9674a8bf05b2b0f9df59729a0bbfa56a3c` | `j$/time/*` Desugaring | **لا يُنقل** | يُفعَّل عبر `isCoreLibraryDesugaringEnabled = true` في Gradle |
| `classes4.dex` | 962,888 | `5740c76c2d0d4f3921b4093221c784290723aafd5e17c2ab065262649033dd96` | بايت كود معتّم + FTP + MPVLib | **لا يُنقل** | تُضاف اعتماديات Kotlin/Gradle الرسمية النظيفة |
| `stamp-cert-sha256` (الجذر + `config.*`) | 32 | `1d9c2a02a93816ff5c7ae64f9aad02c23de49dc514620db1a7ad624d2a83679c` | ختم توزيع Google Play | **لا يُنقل** | خاص بحزمة المتجر الأصلية |
| `DebugProbesKt.bin` | 1,728 | `065bd792b8527764f33147188302af5bf9e2a8da40fde0830dc111ad26dae40e` | ملف تصحيح Coroutines | **لا يُنقل** | يُولَّد تلقائياً |
| `client_analytics.proto` | 2,982 | `0c76732776772b260528558f9b675a49529cad785c421ca11b487179b8162610` | Firebase Analytics | **لا يُنقل** | لا تُستخدم خدمات Firebase الأصلية |
| `manifest.json` | 1,497 | `0492585e2d0d77a8530ed15ea32e574183c3442a220d88a355b2cb206688ae82` | بيانات تعريف XAPK | **لا يُنقل** | مرجع فقط |
| `*.properties` (25 ملفاً في الجذر) | متنوعة | — | بيانات تعريف Firebase / Billing / Integrity / Play Services | **لا يُنقل** | لا تُعاد استخدام خدمات المتجر/Firebase الأصلية |
| `assets/PublicSuffixDatabase.list` | 132,737 | `c75ab827afd7ffff59a51b14729c25dbfc3b45237eb40ccf02bec7b7d44304a4` | قائمة نطاقات OkHttp | **لا يُنقل** | مضمّنة تلقائياً داخل اعتمادية `okhttp3` |
| `assets/dexopt/baseline.prof` | 25,045 | `d9cc6243ab75157943f5054a2c4cffa75aee0909815214b1ca8155e907fd6c58` | ملف Baseline Profile لحزمة Chillio | **لا يُنقل** | يُولَّد Baseline Profile جديد للتطبيق المستقل |
| `assets/dexopt/baseline.profm` | 3,131 | `d9cc58ec2611883199c7200ceab1db6c2f4bb1d175db112447bfb87565776648` | Metadata لملف Baseline Profile | **لا يُنقل** | خاص بالحزمة الأصلية |
| ملفات قالب الويب (`bun.lock`, `index.html`, `metadata.json`, `package.json`, `tsconfig.json`, `vite.config.ts`, `.env.example`, `.gitignore`, `src/*`) | متنوعة | — | قالب بيئة AI Studio Web | **لا يُنقل** | ليست جزءاً من تطبيق Android |

---

## 3. الملفات الفارغة (0 بايت) — ممنوع النقل نهائياً

| المسار الأصلي | الحجم | SHA-256 | الحالة | الإجراء والبديل في `android-app/` |
|---|---:|---|---|---|
| `config.xhdpi/res/drawable-xhdpi-v4/abc_scrubber_track_mtrl_alpha.9.png` | **0 B** | `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855` | **فاسد / 0 بايت (AppCompat)** | **لا يُنقل** — يُستخدم شريط Material 3 / Compose `Slider` الافتراضي |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_paramount.png` | **0 B** | `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855` | **فاسد / 0 بايت (علامة تجارية)** | **لا يُنقل** — يُستبدل بشارة نصية/بطاقة موحّدة عامة (`ProviderBadge`) في `core/designsystem` دون انتهاك علامة تجارية |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_peacock.png` | **0 B** | `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855` | **فاسد / 0 بايت (علامة تجارية)** | **لا يُنقل** — يُستبدل بشارة نصية/بطاقة موحّدة عامة (`ProviderBadge`) في `core/designsystem` دون انتهاك علامة تجارية |

---

## 4. الصور النقطية (`config.xhdpi/`, `mipmap-*/`, `drawable-xxxhdpi-v4/`, `premium_badge.webp`) والتدقيق القانوني

### أ. ملفات AppCompat وGoogle Play الافتراضية (لا تُنقل)
- `config.xhdpi/res/drawable-ldrtl-xhdpi-v17/abc_spinner_mtrl_am_alpha.9.png` (`417 B`)
- 32 ملف `config.xhdpi/res/drawable-xhdpi-v4/abc_*` (من بينها `abc_scrubber_track_mtrl_alpha.9.png` الفارغ 0 بايت أعلاه)
- `config.xhdpi/res/drawable-xhdpi-v4/common_full_open_on_phone.png` (`489 B`)
- **السبب:** جميعها موارد AppCompat / Google Play Services قياسية وتُوفَّر تلقائياً عبر مكتبات Material 3 / AndroidX.

### ب. أيقونات البروتوكولات والحسابات (تُستبدل بأيقونات Vector/Compose نظيفة أو أصلية عامة)

| المسار الأصلي | الحجم (بايت) | SHA-256 | الحالة | الوجهة في `android-app/` | القرار والسبب القانوني/التقني |
|---|---:|---|---|---|---|
| `config.xhdpi/res/drawable-xhdpi-v4/account_xtream.png` | 7,946 | `a78fe3fa4a7d3782cfa1aae910c72b0039e4c6e4c2d120036034c845c06dd948` | سليم (`200×200`) | `core/designsystem/src/main/res/drawable/ic_account_xtream.xml` (بديل Vector نظيف) | **استبدال بأيقونة Vector عامة** لتجنب شعارات طرف ثالث غير موثقة الترخيص ولضمان حدة العرض على 4K TV |
| `config.xhdpi/res/drawable-xhdpi-v4/account_m3u.png` | 5,976 | `8ad2debe2ab27c3863185c3969e146eb1321d3374782381f883da5620d46b237` | سليم (`200×200`) | `core/designsystem/src/main/res/drawable/ic_account_m3u.xml` (بديل Vector نظيف) | استبدال بأيقونة قائمة تشغيل Vector نظيفة |
| `config.xhdpi/res/drawable-xhdpi-v4/account_dav.png` | 6,780 | `31eb6decdc465109edbfbf3cbaccee8975ad59d83dcd469e51e0cf6119cbd2ba` | سليم (`200×200`) | `core/designsystem/src/main/res/drawable/ic_account_webdav.xml` (بديل Vector نظيف) | استبدال بأيقونة سحابة/مجلد WebDAV Vector نظيفة |
| `config.xhdpi/res/drawable-xhdpi-v4/account_ftp.png` | 4,896 | `125da3390b387392445c2b1f29e0eada22e66333b4e86a984f3447a003e34d7d` | سليم (`200×200`) | `core/designsystem/src/main/res/drawable/ic_account_ftp.xml` (بديل Vector نظيف) | استبدال بأيقونة خادم/FTP Vector نظيفة |
| `config.xhdpi/res/drawable-xhdpi-v4/account_putio.png` | 8,875 | `23e01d489e75fec0c9aa38ef4ebc8845cb9c1c34272561d0d9f315c72062a934` | سليم (`200×200`)، علامة Put.io | `core/designsystem/...` (**شارة نصية/أيقونة سحابية عامة**) | تجنّب إعادة توزيع شعار تجاري لـ Put.io بدون ترخيص رسمي |
| `config.xhdpi/res/drawable-xhdpi-v4/account_clp.png` | 1,340 | `96281646d9c4fc6f61dbe210e595ab0597c8d4827ca85238075beb18608bae1e` | سليم (`200×200`)، بروتوكول ChillLink الخاص | **لا يُنقل** | خاص بخلفية `api.chillio.app` المغلقة؛ غير مستخدم في النسخة المستقلة |

### ج. شعارات التطبيق والهوية البصرية (علامة تجارية مملوكة لـ LumosLabs — تُستبدل بهوية مستقلة)

| المسار الأصلي (الجذر أو داخل `app.lumoslabs.chillio.zip`) | الحجم (بايت) | SHA-256 | الحالة | الوجهة في `android-app/` | القرار والسبب |
|---|---:|---|---|---|---|
| `config.xhdpi/res/drawable-xhdpi-v4/chillio_logo.png` | 14,654 | `4062e1c13c08c50acc0f530e426518de64f075a28ca23a8330bd5ae76875ce6d` | سليم (`1280×768`) — **علامة تجارية Chillio** | `core/designsystem/...` (**شعار Vector مستقل جديد**) | **عدم نقل** — استخدام هوية بصرية مستقلة مستلهمة من ألوان Midnight (`#1C1C4C` / `#344C70` / `#FFFFFF`) |
| `icon.png` (الجذر) == `res/mipmap-xxxhdpi-v4/ic_launcher.png` (داخل ZIP) | 36,509 | `4375dfc7ecb516f57fec68a23680ed1106c0d83efca1526c88d70c744f9ea5f5` | **مكرر** — علامة تجارية Chillio | `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` (أيقونة Adaptive جديدة) | **عدم نقل** — إنشاء Adaptive Icon + Monochrome جديدة مستقلة |
| `res/mipmap-mdpi-v4/ic_launcher.png` (داخل ZIP) | 3,647 | `a738b3cd4b9753c9e9d4bb409f93a277f3cf0028e35beb71a29c5cde27534480` | علامة تجارية | **لا يُنقل** | تُستبدل بأيقونة التطبيق المستقل |
| `res/mipmap-hdpi-v4/ic_launcher.png` (داخل ZIP) | 7,229 | `a411e1ef6f748ce52fe3e14266f8273ac8a6210f6ce4162d322a9fd3864da052` | علامة تجارية | **لا يُنقل** | تُستبدل بأيقونة التطبيق المستقل |
| `res/mipmap-xhdpi-v4/ic_launcher.png` (داخل ZIP) | 11,738 | `cc5c55f5925b81bc94794f1153dc6fc62a61e001076f3fdefbc61b2e7a6ba33b` | علامة تجارية | **لا يُنقل** | تُستبدل بأيقونة التطبيق المستقل |
| `res/mipmap-xxhdpi-v4/ic_launcher.png` (داخل ZIP) | 22,883 | `a777a719961807ab3ddb016e65f71fc7e639e73010371824c79da2a30fbac49b` | علامة تجارية | **لا يُنقل** | تُستبدل بأيقونة التطبيق المستقل |
| `res/mipmap-mdpi-v4/app_banner.png` (داخل ZIP) | 52,436 | `a2dac36684f296f502560e0568ae3f4c138ac6f62a261a30209352adb8c092dc` | علامة تجارية (Android TV) | `app/src/main/res/drawable-xhdpi/tv_banner.xml` (بانر مستقل جديد) | **عدم نقل** — يُنشأ Banner مستقل بمقاس `320×180dp` لـ Leanback |
| `res/mipmap-hdpi-v4/app_banner.png` (داخل ZIP) | 99,700 | `6d558f3bd09c5443936bf41a37ce6cc811a4b9c1cf8b87f464025ec2b8427f3f` | علامة تجارية | **لا يُنقل** | تُستبدل ببانر التطبيق المستقل |
| `res/mipmap-xhdpi-v4/app_banner.png` (داخل ZIP) | 156,910 | `bd0a22f60dca10bcdc5411eb08bd13d1399e9881a33b974e17abc05d34476f30` | علامة تجارية | **لا يُنقل** | تُستبدل ببانر التطبيق المستقل |
| `res/mipmap-xxhdpi-v4/app_banner.png` (داخل ZIP) | 358,540 | `accb6844cdd0c9386b7a15cbea50094a823168c6bc4843cca4782db27d6a60d1` | علامة تجارية | **لا يُنقل** | تُستبدل ببانر التطبيق المستقل |
| `res/mipmap-xxxhdpi-v4/app_banner.png` (داخل ZIP) | 575,954 | `d197177033c8bdb1e2475fb2f2044a997bd4d9df9036acf07f091332cced0a50` | علامة تجارية | **لا يُنقل** | تُستبدل ببانر التطبيق المستقل |
| `res/drawable/premium_badge.webp` (داخل ZIP) | 34,848 | `26c79518819eebdc632cf699e50860c22d1bab23e0a978b76d4db937cd67784b` | سليم (`1051×311`) — شارة Paywall أصلية | **لا يُنقل** | لا يوجد Paywall/RevenueCat في النسخة المستقلة |

### د. شعارات منصات البث (علامات تجارية لطرف ثالث — سياسة الاستبدال القانوني)

جميع الشعارات التسعة الصالحة والملفين الفارغين هي **علامات تجارية مسجّلة** لشركات طرف ثالث (Apple, Disney, HBO, Hulu, Netflix, Amazon Prime, Shahid/MBC, Showtime, WATCH IT, Paramount, Peacock). **التزاماً بالضابط الهندسي رقم 13 (عدم نقل علامات تجارية دون التحقق من حق الاستخدام):** **لن تُنقل هذه الشعارات النقطية إلى التطبيق المستقل**، وتُستبدل بمكوّن `StreamingProviderChip` نصي أنيق في `core/designsystem` يعرض اسم المنصة بلون مميّز متناسق مع الثيم عند التصفية (مع دعم العرض بالعربية والإنجليزية).

| المسار الأصلي | الحجم (بايت) | SHA-256 | الحالة | القرار |
|---|---:|---|---|---|
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_apple.png` | 1,095 | `b965cc104cd2481a9dcb52613eebaa8159cbdd75ff09ca14fff6491518541630` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`Apple TV+`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_disney.png` | 5,516 | `ae6ab0f3b093990345834b56c0d9045bf4c1571d78013bfb318adc9c7bd7e56e` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`Disney+`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_hbo.png` | 30,653 | `9bb7d94a5fed024f469e6a4425b373da15ccd550f80a03ff9e3ff3b6f2489bee` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`Max / HBO`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_hulu.png` | 728 | `739fa97893624d195fb99bb884f441f435d739fae7df65c1e617d289886812ff` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`Hulu`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_netflix.png` | 3,529 | `c04c7e3ddea140c6c4d871387f733feaaac05efbb14781e6edb94c7cdc0bce59` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`Netflix`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_prime.png` | 1,855 | `6d6b85803d69c06f9302e433fe10a791091b3feae310051890e1c4c7af1d98f3` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`Prime Video`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_shahid.png` | 1,308 | `4ef9681399c531dac705f4432f964d23e4eda94a2da75edfd763eb6fc5294e24` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`Shahid / شاهد`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_showtime.png` | 1,689 | `995906295f285c64ec902779aed7fc78c8969d726b4b89c88f947d532bd232e1` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`Showtime`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_watchit.png` | 8,686 | `3d3b9b60c7fae994f84e8d3a946c1cfa50c5b66bea3f1d60e3fca1fc3c114e59` | سليم — علامة تجارية | استبدال بشارة نصية عامة (`WATCH IT`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_paramount.png` | **0** | `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855` | **فارغ (0 بايت)** | عدم نقل — شارة نصية عامة (`Paramount+`) |
| `config.xhdpi/res/drawable-xhdpi-v4/media_provider_peacock.png` | **0** | `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855` | **فارغ (0 بايت)** | عدم نقل — شارة نصية عامة (`Peacock`) |

### هـ. شارات التقييم (`res/drawable-xxxhdpi-v4/` داخل `app.lumoslabs.chillio.zip`)

| المسار الأصلي (داخل ZIP) | الحجم (بايت) | SHA-256 | الحالة | القرار القانوني والوجهة |
|---|---:|---|---|---|
| `res/drawable-xxxhdpi-v4/rating_imdb.png` | 2,166 | `439c227e88fd65035782cc3cb6c8fe22a7c3a6964c37def996f23e4afd26214a` | سليم — علامة IMDb | استبدال بشارة نصية `RatingPill("IMDb", score, #F5C518)` في `core/designsystem` |
| `res/drawable-xxxhdpi-v4/rating_metascore.png` | 30,929 | `d4dff54469e1c6f849077f6892c72794d5345f17bb90f0e57c0333f876d58244` | سليم — علامة Metacritic | استبدال بمربّع تقييم نصي ملوّن حسب الدرجة (`>=61` أخضر، `>=40` أصفر، `<40` أحمر) |
| `res/drawable-xxxhdpi-v4/rating_rottentomatoes_fresh.png` | 3,373 | `c9193e9f832780b02ec7da6fd975b766187aa019f1bb68d0da64b898da886a94` | سليم — علامة RT | استبدال بشارة نصية `Critics` بأيقونة طازج/شعاعية عامة |
| `res/drawable-xxxhdpi-v4/rating_rottentomatoes_rotten.png` | 28,288 | `05bea850affdaf93dba545caa580fb939397b65bbf7e8fba0f8c643a21d1c223` | سليم — علامة RT | استبدال بشارة نصية بأيقونة شعاعية عامة |
| `res/drawable-xxxhdpi-v4/rating_rottentomatoes_popcorn_good.png` | 5,185 | `50b55b05337fa3f13d11bddbb0bf0e0f04a3f8d874daa7d2b54d443966f865e6` | سليم — علامة RT | استبدال بشارة نصية `Audience` بأيقونة شعاعية عامة |
| `res/drawable-xxxhdpi-v4/rating_rottentomatoes_popcorn_bad.png` | 4,813 | `39e099c30d61d787b7aa39523561a665408eee5c1ebb07f1de4dba6a16391deb` | سليم — علامة RT | استبدال بشارة نصية `Audience` بأيقونة شعاعية عامة |
| `res/drawable-xxxhdpi-v4/rating_tmdb.png` | 66,675 | `3f9a5323664cb01aec1a4c1fec28de00f011d6fbbc143a982bc1d233b3f87e60` | سليم — شارة TMDB | **مسموح عند ربط TMDB** بشروط إسناد TMDB API الرسمية (أو نص/إسناد رسمي في شاشة `About` و`Details`) |

---

## 5. الخطوط والأيقونات الشعاعية وحركات Lottie

### أ. الخطوط (`res/font/` داخل `app.lumoslabs.chillio.zip`) — تم التحقق برمجياً من `cmap`

تم فحص جدول `cmap` (صيغتي `Format 4` و`Format 12`) في كل ملف `.ttf` للنطاقات العربية (`U+0600–06FF`, `U+0750–077F`, `U+08A0–08FF`, `U+FB50–FDFF`, `U+FE70–FEFF`): **جميع الملفات الـ 10 تحتوي على `0` حرف عربي (`Arabic=False`).**

| المسار الأصلي (داخل ZIP) | الحجم (بايت) | الإصدار | حروف عربية (`cmap`) | SHA-256 | الحالة | الوجهة في `android-app/` | القرار |
|---|---:|---|---:|---|---|---|---|
| `res/font/nunito_light.ttf` | 39,280 | v3.602 | **0** | `b5d71138ce9349775c6a4f39ed1da520187587f135112d47a418448cf52531b8` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/nunito_light.ttf` | يُعتمد للغة الإنجليزية (LTR) — مصدر OFL رسمي |
| `res/font/nunito_regular.ttf` | 39,288 | v3.602 | **0** | `6577b55338c895e39a55f2e233556e72ebf1b95e3a9f1f64530586ed913e0a31` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/nunito_regular.ttf` | يُعتمد للغة الإنجليزية (LTR) |
| `res/font/nunito_medium.ttf` | 39,332 | v3.602 | **0** | `5ba31ada069329f8002147dbfe9e2f9de27265b481949a95fe556ef05eb29699` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/nunito_medium.ttf` | يُعتمد للغة الإنجليزية (LTR) |
| `res/font/nunito_semibold.ttf` | 39,380 | v3.602 | **0** | `6cbd0848d1651d883736fd241be2ebded5cd0f3a06f7dbb9d5ec116ef46f4092` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/nunito_semibold.ttf` | يُعتمد للغة الإنجليزية (LTR) |
| `res/font/nunito_bold.ttf` | 39,240 | v3.602 | **0** | `642c1ef40832cdd5e05b1e637cdbc47e696d36e4c4fb1ac0440b5e92687b3772` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/nunito_bold.ttf` | يُعتمد للغة الإنجليزية (LTR) |
| `res/font/quicksand_light.ttf` | 97,096 | v3.000 | **0** | `6886a0cc046f686511ac860f8c19cd16bef5a91ab2ba46b3f76507454718abe6` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/quicksand_light.ttf` | يُعتمد للعناوين الإنجليزية (LTR) |
| `res/font/quicksand_regular.ttf` | 95,440 | v3.000 | **0** | `766f6d81bc3ddc2201ec59be9b18d917e1f6fbb8600c69b573791bb7d01ac94c` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/quicksand_regular.ttf` | يُعتمد للعناوين الإنجليزية (LTR) |
| `res/font/quicksand_medium.ttf` | 94,616 | v3.000 | **0** | `a758c1bccf8fb64e03506b7b1fc39dea3a298829e3a25602bd1e65303abad9da` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/quicksand_medium.ttf` | يُعتمد للعناوين الإنجليزية (LTR) |
| `res/font/quicksand_semibold.ttf` | 34,496 | v3.006 | **0** | `cab75bf7d598a2e68bd34e251cddc8a9be0c994279b7fb486510b5cbea7f5242` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/quicksand_semibold.ttf` | يُعتمد للعناوين الإنجليزية (LTR) |
| `res/font/quicksand_bold.ttf` | 96,204 | v3.000 | **0** | `f3d4b33309aeccaede4e371a935608af5be8f640ed51af6f393a523c02e24f1a` | سليم (لاتيني فقط، OFL) | `core/designsystem/src/main/res/font/quicksand_bold.ttf` | يُعتمد للعناوين الإنجليزية (LTR) |
| *(إضافة مطلوبة — غير موجود في المستودع)* | — | SIL OFL 1.1 | **كاملة** | — | **ناقص `[MISSING]`** | `core/designsystem/src/main/res/font/ibm_plex_sans_arabic_{light,regular,medium,semibold,bold}.ttf` *(أو Cairo / Noto Sans Arabic)* | **إلزامي** لدعم العربية RTL بأوزان Light/Regular/Medium/SemiBold/Bold من مصدر SIL OFL 1.1 رسمي |

### ب. الأيقونات الشعاعية (`res/drawable/`)
- **إجمالي `res/drawable/` داخل الأرشيف:** **464** ملفاً (`353` مستخرجة على القرص + `111` داخل `app.lumoslabs.chillio.zip` فقط).
- **أيقونات AppCompat/Google/System (لا تُنقل — 39 ملفاً):** `abc_*`, `common_*`, `notification_*`, `googleg_*`, `ic_call_*`, `ic_m3_*` (+ `tooltip_frame_dark.xml` و`tooltip_frame_light.xml` + `btn_checkbox_*` و`btn_radio_*`).
- **الأيقونات الأساسية بنمط Phosphor Icons (68 أيقونة × 6 أوزان = 408 ملفات AXML ثنائية):**
  `ic_amazon_logo`, `ic_arrow_circle_up`, `ic_arrow_counter_clockwise`, `ic_arrow_down`, `ic_arrow_left`, `ic_arrow_line_right`, `ic_arrow_right`, `ic_arrow_up`, `ic_arrows_left_right`, `ic_broadcast`, `ic_caret_right`, `ic_chat_circle_text`, `ic_check`, `ic_check_circle`, `ic_circle`, `ic_circle_half`, `ic_clock`, `ic_closed_captioning`, `ic_cloud`, `ic_compass`, `ic_discord_logo`, `ic_eye`, `ic_eye_slash`, `ic_fast_forward_circle`, `ic_folder`, `ic_folder_plus`, `ic_folder_user`, `ic_frame_corners`, `ic_gear`, `ic_google_play_logo`, `ic_grid_four`, `ic_heart`, `ic_image`, `ic_info`, `ic_layout`, `ic_link`, `ic_lock`, `ic_map_pin`, `ic_paint_brush`, `ic_pause`, `ic_pencil_simple`, `ic_play`, `ic_plugs_connected`, `ic_plus`, `ic_prohibit`, `ic_push_pin`, `ic_qr_code`, `ic_shuffle`, `ic_sliders_horizontal`, `ic_squares_four`, `ic_star`, `ic_star_four`, `ic_storefront`, `ic_television`, `ic_translate`, `ic_trash`, `ic_user_circle`, `ic_user_circle_gear`, `ic_user_circle_plus`, `ic_user_switch`, `ic_warning_circle`, `ic_waveform`, `ic_wifi_high`, `ic_wifi_low`, `ic_wifi_none`, `ic_wifi_slash`, `ic_x`, `ic_x_circle`.
- **حالة التكرار المؤكدة:**
  - `res/drawable/ic_wifi_none_duotone.xml` (`904 B`, `ac1922a565a92ca0c27b27e197e43a46dbb0ee3bd2f58e00a4f29471201626d9`) **مطابق تماماً** لـ `res/drawable/ic_wifi_none_fill.xml` (`904 B`, نفس البصمة). **يُستبعد أحد الملفين ولا يُكرَّر.**
  - `ic_amazon_logo`, `ic_google_play_logo`, `ic_discord_logo`: علامات تجارية خارجية — لا تُنقل إلا إذا دُعمت روابطها الرسمية، وتُستبدل في القوائم العامة بأيقونات متجر/مجتمع عامة.
- **ملاحظة تقنية حاسمة:** جميع ملفات `res/drawable/*.xml` داخل المستودع هي **AXML ثنائية** (`03 00 08 00`) وليست XML نصية، لذلك في المشروع النظيف `core/designsystem` نعتمد **أيقونات Vector XML نصية أصلية/مرخّصة بـ MIT (Material Icons Extended / Phosphor SVG→Vector)** أو نقوم بإنشاء الأيقونات الـ 68 كـ `ImageVector`/XML نظيف في `core/designsystem/src/main/res/drawable/` مع دعم `android:autoMirrored="true"` للأسهم في RTL.
- **الأيقونات المستقلة المخصّصة (داخل `app.lumoslabs.chillio.zip`):**

| المسار الأصلي (داخل ZIP) | الحجم (بايت) | SHA-256 | الحالة | الوجهة / القرار |
|---|---:|---|---|---|
| `res/drawable/ic_channel_placeholder.xml` | 2,288 | `7bded770e59c11b42c97c03210f8da190f57cc3f7be959d1133a532c6c2fe9ae` | AXML ثنائي | يُنشأ بديل نصي نظيف `ic_channel_placeholder.xml` في `core/designsystem` |
| `res/drawable/ic_chevron_down.xml` | 876 | `3b57ba2a58a87603f4f89d6106ca23ebf8d9d2084ee4c97056316ce1fa8ae25f` | AXML ثنائي | يُنشأ بديل نصي نظيف `ic_chevron_down.xml` |
| `res/drawable/ic_confetti_star.xml` | 636 | `c4559374a1216bb4b6fa98a0130c4d7b2bef81a37f854604c9efc9c9ef002dd8` | AXML ثنائي | يُنشأ بديل نصي نظيف (أو يُستغنى عنه إن لم يُستخدم) |
| `res/drawable/ic_search.xml` | 1,044 | `f7b1e7f329cc9e78baa7400aeb9f0d38c26526218793d5eae1dc8f85dd3cd7be` | AXML ثنائي | يُنشأ بديل نصي نظيف `ic_search.xml` |
| `res/drawable/ic_settings.xml` | 3,936 | `8be6232f6ff16486c1ee40655dbb71897a8269808ed1654afa223caf29ac45c5` | AXML ثنائي | يُنشأ بديل نصي نظيف `ic_settings.xml` |
| `res/drawable/sample_avatar.xml` | 6,476 | `03e4021bef84d91eb2569857d798f848ae02f31a729cfc90738e01394159dae5` | AXML ثنائي | يُنشأ مجموعة Avatars شعاعية أصلية نظيفة لـ `feature/profiles` |

- **بقية مجلدات `res/` (`anim`: 16، `color`: 7، `color-v23`: 7، `drawable-v21`: 4، `drawable-v23`: 1، `drawable-watch-v20`: 1، `interpolator`: 7، `layout`: 10، `layout-watch-v20`: 2):** جميعها موارد AppCompat / Material افتراضية (AXML) — **لا تُنقل**.
- **ملفات `res/xml/` داخل ZIP (AXML):**
  - `res/xml/backup_rules.xml` (`376 B`, `880575691202d1726bbb1e0e98ec65c0c3f237e2dd15f5132546f7c9c9b57fe6`) → يُعاد إنشاؤه نصياً في `app/src/main/res/xml/backup_rules.xml` مع استبعاد الأسرار/بيانات الاعتماد من النسخ الاحتياطي غير المشفّر.
  - `res/xml/data_extraction_rules.xml` (`456 B`, `008761ccb5d4c39883ebed522b6a50c1b84e6cf546ba93bc1bdd2ec2f455549f`) → يُعاد إنشاؤه نصياً في `app/src/main/res/xml/data_extraction_rules.xml`.
  - `res/xml/splits0.xml` (`2,340 B`, `61ce42abb7170ae9892196e887bdce7899e91912ddf297cc27c42e81c281c2e1`) → **لا يُنقل** (يُولَّد من Gradle/AAB).

### ج. حركات التحميل Lottie (`res/raw/` داخل `app.lumoslabs.chillio.zip`)

| المسار الأصلي (داخل ZIP) | الحجم (بايت) | المواصفات | SHA-256 | الحالة | الوجهة في `android-app/` | القرار |
|---|---:|---|---|---|---|---|
| `res/raw/loading_animation.json` | 33,143 | Lottie `5.7.0`، `512×512 @ 30fps`، `150` إطاراً | `536949c02b2c72c34d148bf1e7801648cac8004d0e0d1a1f49117ecd3e3f4627` | سليم (JSON نصي) | `core/designsystem/src/main/res/raw/loading_animation.json` *(أو حركة Lottie أصلية/Compose Canvas)* | يفضّل التحقق من رخصتها قبل الشحن أو استخدام حركة تحميل Compose/Lottie أصلية مرخّصة |
| `res/raw/loading_animation_watchio.json` | 3,498 | Lottie `5.7.0`، `500×500 @ 25fps`، `150` إطاراً | `5cde5b9071c1674dfb585f37611d3faeaaeda8c18df945e1c1e9f5e3b438c1ab` | سليم (JSON نصي) | `core/designsystem/src/main/res/raw/` (اختياري) | نفس سياسة التحقق من الترخيص |

---

## 6. تدقيق مكتبات Native (`.so`) الـ 12 — جميعها ARM32 فقط!

> **تحذير حاسم:** جميع المكتبات الـ 12 موجودة في **3 مواقع متطابقة تماماً بـ SHA-256**: `<root>/`، `lib/armeabi-v7a/`، و`config.armeabi_v7a/lib/armeabi-v7a/`. **جميعها `ELF32 LSB EM_ARM (0x28)` (32-bit ARM فقط).** **ممنوع منعاً باتاً** وضع أي منها داخل `arm64-v8a` أو إعادة تسميتها، وممنوع نسخ مكتبات AndroidX يدوياً.

| اسم المكتبة | الحجم (بايت) | نوع ELF | محاذاة `PT_LOAD` | SHA-256 | `DT_NEEDED` | مطابقة النسخ الـ 3 | القرار في `android-app/` |
|---|---:|---|---|---|---|---|---|
| `libandroidx.graphics.path.so` | 7,252 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `41399eba6fc2a60f6f14642375c1824f3cf25eb8fec7397d753730a3ceda3e2b` | `libm, libdl, libc` | نعم | **لا تُنسخ** — تُولَّد لـ ARM32+ARM64 من `androidx.graphics:graphics-path` |
| `libdatastore_shared_counter.so` | 4,416 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `716c5d8d2cac8ca0edf65da8f139c7886b726ac79d542a14edeb94994ba6d3dc` | `libm, libdl, libc` | نعم | **لا تُنسخ** — تُولَّد لـ ARM32+ARM64 من `androidx.datastore` |
| `libc++_shared.so` | 7,422,084 | `ELF32 LSB EM_ARM` | **`0x1000` (4KB!)** | `7ce65fd0fdd49236bc2ee618f6968dbb3fca46434845f563f2bb4c994878853e` | `libc, libm, libdl` | نعم | **لا تُنسخ** — تُولَّد لـ ARM32+ARM64 من Android NDK الرسمي (مع محاذاة 16KB إن استُخدم Native) |
| `libavcodec.so` | 11,644,380 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `d60cc10596b5b7692e92e8b047296e93e9e73455b1d84175ada2e71b73437e13` | `libswresample, libavutil, libm, libandroid, libmediandk, libz, libdl, libc` | نعم | **لا تُنسخ** — Media3 هو المحرك الافتراضي؛ لـ `libmpv` تُجلب/تُبنى ثنائيات رسمية ARM32+ARM64 متوافقة مع LGPL/GPL |
| `libavdevice.so` | 7,136 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `e19c8906b7bff22b70f0c15421e8dbe6a9e82f8fdc334078f12cbc1ee0741ac7` | `libavformat, libavutil, libc` | نعم | **لا تُنسخ** (نفس سياسة FFmpeg/mpv أعلاه) |
| `libavfilter.so` | 3,451,088 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `d272fe2ac837706378f73cac1a3c5f52bbbd067c36e22f291f7de15880046fe6` | `libswscale, libavformat, libavcodec, libswresample, libavutil, libm, libc` | نعم | **لا تُنسخ** (نفس سياسة FFmpeg/mpv أعلاه) |
| `libavformat.so` | 2,661,388 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `704df1cc12aa5b1bfa3b441faaf82239adc566b5594d44c3c1f3438340dc1389` | `libavcodec, libavutil, libm, libz, libc` | نعم | **لا تُنسخ** (نفس سياسة FFmpeg/mpv أعلاه) |
| `libavutil.so` | 649,704 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `5da96d857289758af096eb343972fe3f0aa22391bb253637c409b533ea1ece9f` | `libm, libandroid, libdl, libc` | نعم | **لا تُنسخ** (نفس سياسة FFmpeg/mpv أعلاه) |
| `libswresample.so` | 90,104 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `a176d01ffbec4ac5a2ad76a9dc5e377d289f3cc31a338e154ecbe8c3fbf920f5` | `libavutil, libm, libc` | نعم | **لا تُنسخ** (نفس سياسة FFmpeg/mpv أعلاه) |
| `libswscale.so` | 776,636 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `6f1258c48a8912fd53faaf2d5fa9ac0de64a127d8c6f45e718aa6087b91b56a4` | `libavutil, libm, libc` | نعم | **لا تُنسخ** (نفس سياسة FFmpeg/mpv أعلاه) |
| `libmpv.so` | 5,214,320 | `ELF32 LSB EM_ARM` | `0x4000` (16KB) | `10ca5468e8538e37eb27c8f564133411f6186819ec3c20daa4fa41f8f6082456` | `libm, libz, libdl, libavcodec, libavfilter, libavformat, libavutil, libc++_shared, libswresample, libswscale, libandroid, libavdevice, libOpenSLES, libEGL, libc` | نعم | **لا تُنسخ** — تُستخدم لاحقاً فقط عبر حزمة `mpv-android` / بناء NDK مستقل للمعماريتين `armeabi-v7a` و`arm64-v8a` |
| `libplayer.so` | 16,020 | `ELF32 LSB EM_ARM` | **`0x1000` (4KB!)** | `cea6abd22ff90e7a7b5297f474f3e9d0909cb92954190ac852fae402eab8c20e` | `libswscale, libavcodec, libmpv, liblog, libGLESv3, libEGL, libc, libm, libc++_shared, libdl` | نعم | **لا تُنسخ** — جسر JNI خاص بالتطبيق الأصلي |

> **ملاحظة محاذاة 16KB:** اثنتان من المكتبات الـ 12 (`libc++_shared.so` و`libplayer.so`) محاذاتهما `0x1000` (4KB) وليست `0x4000` (16KB). في تطبيقنا النظيف، يتم التحقق من جميع ملفات `arm64-v8a/*.so` عبر `readelf -l` لضمان توافق 16KB page size المطلوب لـ Android 15/16 (`targetSdk 36`).

---

## 7. حزم اللغات الـ 10 الموجودة في `challllllll1`

| المسار الأصلي | الحجم (بايت) | SHA-256 | الحالة | القرار |
|---|---:|---|---|---|
| `config.de/resources.arsc` | 74,508 | `f43b03b3cd8c5d500a33f34ca1305c851e044418f1d1e56f4e8252cce65d4276` | ARSC ثنائي (ألماني) | عدم نقل — مشروع نظيف يبدأ بـ EN + AR RTL |
| `config.es/resources.arsc` | 74,912 | `456ead817693ca26e49032786d597cd9a0bf8fe1bc25b2fcf21cd770f26042a3` | ARSC ثنائي (إسباني) | عدم نقل |
| `config.fr/resources.arsc` | 75,424 | `c3b93c683b8917f165b959ddb0909651d5a4283b562f6f117130fd8f6197c2b4` | ARSC ثنائي (فرنسي) | عدم نقل |
| `config.it/resources.arsc` | 73,572 | `c3f7ee912a09e3e4315131fcac0ab9371ec88bacbdc9bff86a6411818ed2b502` | ARSC ثنائي (إيطالي) | عدم نقل |
| `config.ja/resources.arsc` | 79,268 | `3c88b690bf429ab271b352800b14e98af4e924054a099d204505e83e97ce0f37` | ARSC ثنائي (ياباني) | عدم نقل |
| `config.ko/resources.arsc` | 74,604 | `35a6c4c83f84b5112ef890ece8a38f5affe224584adb861294aa2894940a0afd` | ARSC ثنائي (كوري) | عدم نقل |
| `config.pt/resources.arsc` | 111,268 | `5c667dbdd5ae2b11a024405af78178cc78295f9f24992b7cf7299ed23328e520` | ARSC ثنائي (برتغالي) | عدم نقل |
| `config.ru/resources.arsc` | 89,156 | `bf7c19245cb0eeb9e2db0c1c82ca6a65cd53ea4b568098b2e3a042d804c9024b` | ARSC ثنائي (روسي) | عدم نقل |
| `config.tr/resources.arsc` | 73,548 | `f03d031bfed270c9eb7f4bf3bd8e9dd7b0e7c678d27c99f581f9b40068d4de71` | ARSC ثنائي (تركي) | عدم نقل |
| `config.zh/resources.arsc` | 105,572 | `803fa545d9f1e899c5c1cce8d33dee8feb3d36ee2b3198b4e210cd6b81baac69` | ARSC ثنائي (صيني) | عدم نقل |
| *(اللغة العربية `ar`)* | — | — | **غير موجودة (`[MISSING]`)** | **إنشاء `values-ar/strings.xml` عربية طبيعية كاملة من الصفر** |

---

## 8. ملخص معيار القبول (Gate 1 Checklist)

- [x] فحص جميع محتويات الفرع `challllllll1` (693 ملفاً، بما فيها `analysis-report/` الـ 11 ملفاً، `AndroidManifest.xml`، `resources.arsc`، `res/`، `config.xhdpi/`، `config.{de,es,fr,it,ja,ko,pt,ru,tr,zh}/`، `config.armeabi_v7a/`، `lib/armeabi-v7a/`، والأرشيفات الثلاثة).
- [x] توثيق المسار الأصلي + الحجم + بصمة SHA-256 الكاملة + الحالة + الوجهة في `android-app/...` + السبب لكل مورد وفئة.
- [x] التحقق البرمجي من الملفات الفارغة الـ 3 (`0` بايت) واستبعادها تماماً.
- [x] التحقق البرمجي من جدول `cmap` في الخطوط الـ 10 (`arabic_glyphs=0` في جميعها) وتحديد خط عربي مرخّص بديل.
- [x] رصد جميع التكرارات (36 مجموعة SHA-256، بما فيها `ic_wifi_none_duotone.xml` == `ic_wifi_none_fill.xml`، و`icon.png` == `ic_launcher.png`، وAPK المتداخل `config.xhdpi/app.lumoslabs.chillio.apk`، والنسخ الثلاثية لـ 12 ملف `.so`).
- [x] توثيق السياسة القانونية للعلامات التجارية (استبدال شعارات المنصات والتقييمات وChillio ببدائل نظيفة/نصية عامة).
- [x] توثيق الفحص الثنائي ELF32 ومحاذاة `PT_LOAD` و`DT_NEEDED` لجميع المكتبات الـ 12 الأصلية.
- [x] توثيق أن جميع الـ 521 ملف `res/**/*.xml` هي AXML ثنائية وليست نصية.
- [x] توثيق التباينات الحقيقية بين `analysis-report/` القديم وحالة الفرع `challllllll1` الفعلية.
- [x] **عدم تعديل أو حذف أو إعادة تسمية أي ملف أصلي في المستودع.**
