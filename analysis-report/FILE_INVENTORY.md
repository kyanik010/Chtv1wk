# جرد الملفات الكامل (File Inventory) — Chillio IPTV Smart Player Pro 1.4.0

> ملاحظة منهجية: الجرد يشمل جميع الملفات والمجلدات داخل بيئة العمل **باستثناء** `node_modules/` و`.git/` و`analysis-report/`. تم فصل ملفات قالب الويب الأساسية (`index.html`, `package.json`, `bun.lock`, `vite.config.ts`, `tsconfig.json`, `metadata.json`, `.env.example`, `.gitignore`, `src/`) عن ملفات الحزمة الأصلية.

## 1. الإحصاءات الإجمالية `[CONFIRMED]`
- **إجمالي المجلدات (بعد الاستثناء):** `64` مجلداً
- **إجمالي الملفات (بعد الاستثناء):** `783` ملفاً
- **إجمالي الحجم بالبايت:** `40,735,106` بايت (≈ `38.85 MiB`)
- **الملفات غير القابلة للقراءة:** `0`
- **الملفات الفارغة (0 بايت):** `3` ملفات:
  1. `config.xhdpi/res/drawable-xhdpi-v4/abc_scrubber_track_mtrl_alpha.9.png` (`0 B`)
  2. `config.xhdpi/res/drawable-xhdpi-v4/media_provider_paramount.png` (`0 B`)
  3. `config.xhdpi/res/drawable-xhdpi-v4/media_provider_peacock.png` (`0 B`)

## 2. توزيع الملفات حسب المجلد الرئيسي `[CONFIRMED]`
| المسار | عدد الملفات | الحجم بالبايت | الوصف |
|---|---:|---:|---|
| `<root>` | 42 | 29,222,387 | يضم ملفات Base APK المستخرجة + `app.lumoslabs.chillio.zip` + `manifest.json` + `icon.png` + ملفات قالب الويب |
| `res/` | 551 | 2,665,900 | موارد Android (XML ثنائي، PNG، WebP، TTF، JSON/Lottie) |
| `META-INF/` | 119 | 72,842 | ملفات إصدارات المكتبات (`.version` عددها 102)، التراخيص، `services`، إعدادات native-image وGradle |
| `config.xhdpi/` | 57 | 8,559,370 | Split APK للكثافة `xhdpi` + **نسخة متداخلة مكررة** من Base APK (`app.lumoslabs.chillio.apk`) |
| `assets/` | 3 | 160,913 | `PublicSuffixDatabase.list` + ملفي تحسين ART (`baseline.prof`, `baseline.profm`) |
| `kotlin/` | 8 | 53,396 | ملفات `*.kotlin_builtins` القياسية للغة Kotlin |
| `src/` | 3 | 298 | ملفات قالب ويب AI Studio فقط (ليست من التطبيق الأصلي) |

## 3. توزيع الامتدادات وأنواع المحتوى الحقيقية (Magic Bytes) `[CONFIRMED]`
- **الامتدادات:** `.xml` (523)، `.version` (102)، `.png` (71)، `.properties` (25)، `.ttf` (10)، بدون امتداد (8)، `.kotlin_builtins` (8)، `.json` (7)، `.txt` (7)، `.dex` (4)، `.arsc` (2)، `.tsx` (2)، `.apk` (1)، `.zip` (1)، `.webp` (1)، `.bin` (1)، `.proto` (1)، `.list` (1)، `.prof` (1)، `.profm` (1)، `.textproto` (1)، أخرى خاصة بقالب الويب (`.example`, `.lock`, `.html`, `.ts`, `.css`).
- **الأنواع الحقيقية من البصمة الثنائية (Magic Bytes):**
  - Android Binary XML (AXML) `03 00 08 00`: **523** ملفاً
  - ASCII/UTF-8 text: **147** ملفاً
  - PNG image `89 50 4E 47`: **68** ملفاً (بينما 3 ملفات `.png` فارغة 0 بايت)
  - OpenType/TrueType Font: **10** ملفات
  - JSON: **8** ملفات
  - Kotlin builtins (`00 00 00 03 00 00 00 01`): **8** ملفات
  - Dalvik Executable (DEX v037): **4** ملفات
  - Empty (0 bytes): **3** ملفات
  - ZIP/APK/JAR archive (`50 4B 03 04`): **2** (`app.lumoslabs.chillio.zip` و`config.xhdpi/app.lumoslabs.chillio.apk`)
  - Android Resource Table (ARSC `02 00 0C 00`): **2** (`resources.arsc` و`config.xhdpi/resources.arsc`)
  - WebP image (`RIFF....WEBP`): **1** (`res/drawable/premium_badge.webp`)
  - Java class bytecode (`CA FE BA BE`): **1** (`DebugProbesKt.bin`)
  - Text XML/HTML/SVG: **1** (`index.html`)
  - Binary (`stamp-cert-sha256`): **2**
  - Binary (`PublicSuffixDatabase.list`, `baseline.prof`, `baseline.profm`): **3**

## 4. فحص الأرشيف المضغوط `app.lumoslabs.chillio.zip` `[CONFIRMED]`
- **الحجم المضغوط:** `16,562,620` بايت
- **عدد العناصر الداخلية:** `771` عنصراً
- **إجمالي الحجم غير المضغوط:** `24,099,955` بايت
- **فحص سلامة CRC (`testzip()`):** سليم تماماً (`None` — لا توجد أخطاء ضغط أو تلف)
- **المطابقة مع الملفات المستخرجة على القرص:** تطابق `100%` (`only_in_zip = 0`, `only_in_fs = 0`, `diff_size = 0` باستثناء ملفات قالب الويب)

## 5. اكتشاف ملف APK متداخل ومكرر داخل `config.xhdpi/` `[CONFIRMED]`
تم اكتشاف ملف `config.xhdpi/app.lumoslabs.chillio.apk` بحجم `8,420,878` بايت (`712` عنصراً، CRC سليم). بمقارنة **SHA-256** لملفاته الداخلية مع ملفات الجذر، ثبت أنها **مطابقة حرفياً** للـ Base APK:
| الملف | النتيجة | أول 16 خانة من SHA-256 |
|---|---|---|
| `AndroidManifest.xml` | IDENTICAL | `3e8dcfed954c146f...` |
| `resources.arsc` | IDENTICAL | `e0fd31b48c2c89f5...` |
| `classes.dex` | IDENTICAL | `e05a6e5752199b42...` |
| `classes2.dex` | IDENTICAL | `bab83aff9e3a6d3a...` |
| `classes3.dex` | IDENTICAL | `c30daf2e4df0f5c9...` |
| `classes4.dex` | IDENTICAL | `5740c76c2d0d4f39...` |

## 6. بصمات SHA-256 للملفات الأساسية `[CONFIRMED]`
| الملف | الحجم (بايت) | SHA-256 |
|---|---:|---|
| `app.lumoslabs.chillio.zip` | 16,562,620 | `4aa383b00f5ec65b8e528fbcbc8d1afa3d1991d82a1eca6bcb98a2f930bf90db` |
| `AndroidManifest.xml` | 21,612 | `3e8dcfed954c146fab3cbd2a23eade24320894041f0bdaf2cc3d38e3f3da03c9` |
| `resources.arsc` | 209,184 | `e0fd31b48c2c89f55aaf2b648b76abdf95bd416279b94142d722b2da981b856d` |
| `classes.dex` | 11,109,088 | `e05a6e5752199b42a61b7a04063fef8a902be73646aa41aebc5b0d1901987fdd` |
| `classes2.dex` | 48,564 | `bab83aff9e3a6d3a9d60de4660e31b8487f7b92cad14908cdaf3f1234c6c1cce` |
| `classes3.dex` | 191,672 | `c30daf2e4df0f5c97ddd79bd7eebdf9674a8bf05b2b0f9df59729a0bbfa56a3c` |
| `classes4.dex` | 962,888 | `5740c76c2d0d4f3921b4093221c784290723aafd5e17c2ab065262649033dd96` |
| `icon.png` | 36,509 | `4375dfc7ecb516f57fec68a23680ed1106c0d83efca1526c88d70c744f9ea5f5` |
| `manifest.json` | 1,497 | `0492585e2d0d77a8530ed15ea32e574183c3442a220d88a355b2cb206688ae82` |
| `stamp-cert-sha256` | 32 | `1d9c2a02a93816ff5c7ae64f9aad02c23de49dc514620db1a7ad624d2a83679c` |
| `DebugProbesKt.bin` | 1,728 | `065bd792b8527764f33147188302af5bf9e2a8da40fde0830dc111ad26dae40e` |
| `client_analytics.proto` | 2,982 | `0c76732776772b260528558f9b675a49529cad785c421ca11b487179b8162610` |

## 7. المجموعات المكررة (28 مجموعة متطابقة بـ SHA-256) `[CONFIRMED]`
أبرز التكرارات:
- `icon.png` == `res/mipmap-xxxhdpi-v4/ic_launcher.png` (`4375dfc7ecb516f5...`)
- `stamp-cert-sha256` == `config.xhdpi/stamp-cert-sha256` (`1d9c2a02a93816ff...`)
- 3 ملفات فارغة متطابقة (`e3b0c44298fc1c14...`): `abc_scrubber_track_mtrl_alpha.9.png`, `media_provider_paramount.png`, `media_provider_peacock.png`
- `META-INF/androidx.compose.*` ملفات `.version` متطابقة المحتوى (`1.10.3`)، و`kotlinx_coroutines_*.version` (`1.11.0`)، و`androidx.datastore_*.version` (`1.1.7`)، وغيرها.
- `res/drawable/ic_wifi_none_duotone.xml` == `res/drawable/ic_wifi_none_fill.xml` (`ac1922a565a92ca0...`).
- `res/drawable/abc_ratingbar_*_material.xml` (3 ملفات متطابقة).
- `res/interpolator/btn_checkbox_*` و`btn_radio_*` (أزواج متطابقة).

## 8. هيكل المجلدات الكامل (64 مجلداً) `[CONFIRMED]`
- `META-INF/` (مع `androidx/*`, `com/android/build/gradle`, `native-image/io.ktor/ktor-network`, `native-image/okhttp/okhttp`, `org/jetbrains/kotlinx/kotlinx-serialization-core-jvm`, `services`)
- `assets/` (`dexopt/`)
- `config.xhdpi/` (`res/drawable-ldrtl-xhdpi-v17`, `res/drawable-xhdpi-v4`)
- `kotlin/` (`annotation`, `collections`, `concurrent/atomics`, `coroutines`, `internal`, `ranges`, `reflect`)
- `res/` (`anim`, `color`, `color-v23`, `drawable`, `drawable-v21`, `drawable-v23`, `drawable-watch-v20`, `drawable-xxxhdpi-v4`, `font`, `interpolator`, `layout`, `layout-watch-v20`, `mipmap-hdpi-v4`, `mipmap-mdpi-v4`, `mipmap-xhdpi-v4`, `mipmap-xxhdpi-v4`, `mipmap-xxxhdpi-v4`, `raw`, `xml`)
- `src/` (قالب ويب فقط)

## 9. ملاحظة حول مصدر GitHub `[UNVERIFIED]`
المستودع `https://github.com/kyanik010/Chailtv` **لم يُفحص** التزاماً بالقاعدة الصارمة رقم 9 (منع استخدام الإنترنت لجلب معلومات خارجية ونسبها لملفات التطبيق).
