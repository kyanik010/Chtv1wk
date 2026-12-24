# وثيقة التصميم المرجعية (Design Specification) — Chillio 1.4.0

> توثق هذه الوثيقة كل ما ثبت استخراجه من الملفات الفعلية فقط، وتفصل بوضوح بين القيم **`[CONFIRMED]`** المستخرجة مباشرة والقيم التي **`[UNVERIFIED]`** وتتطلب معاينة بصرية للتطبيق الأصلي قبل التثبيت النهائي.

## 1. هوية التطبيق `[CONFIRMED]`
- **الاسم:** Chillio (Chillio IPTV Smart Player Pro)
- **المنصة المستهدفة:** Android TV / Google TV (`android.software.leanback=true`, `touchscreen=false`)
- **دعم RTL:** مفعّل في Manifest (`android:supportsRtl="true"`)، **بدون** ترجمة عربية أو خط عربي مدمج.
- **الاتجاه والتخطيط:** نظام **Single-Activity Jetpack Compose TV** (`Theme.Chillio` بخلفية سوداء نقية `#FF000000`).

## 2. نظام الألوان
### أ. ألوان مؤكدة المصدر `[CONFIRMED]`
| الدور / المصدر | القيمة HEX | مسار المصدر |
|---|---|---|
| خلفية النافذة والتطبيق (`Theme.Chillio`) | `#FF000000` | `resources.arsc` (`@0x7f120134` → `@android:color/black`) |
| تدرج خلفية الأيقونة والبانر | `#1C1C4C`, `#1C1048`, `#1C1448`, `#202050`, `#344C70`, `#385070` | `icon.png`, `res/mipmap-xhdpi-v4/app_banner.png` |
| شعار أبيض | `#FFFFFF` / `#FCFCFC` | `config.xhdpi/res/drawable-xhdpi-v4/chillio_logo.png`, `app_banner.png` |
| لون حركة التحميل الرئيسية (Lottie) | `#BD10E0` على `#000000` | `res/raw/loading_animation.json` |
| لون حركة التحميل الثانوية (Watchio Lottie) | `#FACD6E` | `res/raw/loading_animation_watchio.json` |
| لون نص HEX وحيد داخل DEX | `#A1D6CA` | `classes.dex` |

### ب. ألوان مستخرجة من ثوابت Compose (`const-wide`) في `classes.dex` `[STRONGLY SUPPORTED]`
- *تحتاج مطابقة ديناميكية لتحديد الدور الدقيق لكل لون:*
  - أبيض/أسود/تعتيم: `#FFFFFFFF` (440x), `#FF000000` (4x), `#80000000` (3x)
  - ألوان تمييز بارزة: `#FFFF3E6A` (13x), `#FFFFCC00` (12x), `#FFFF7A5B`, `#FF5BFFCC`, `#FF5B8EFF`
  - ألوان نظام (تنبيه/نجاح/رابط): `#FFFF3B30`/`#FFFF453A` (أحمر), `#FF34C759`/`#FF30D158` (أخضر), `#FF007AFF`/`#FF0A84FF` (أزرق), `#FFFFD60A` (أصفر), `#FF8E8E93` (رمادي)
  - الثيمات المسمّاة المؤكدة داخل الكود: **`Midnight`**, **`Forest`**, **`Lavender Dream`** (بالإضافة لألوان داكنة مثل `#FF191A1F`, `#FF1D1D1D`, `#FF050504`, `#FF2F3E46`, `#FF4A4E69`, `#FF3A3541`).

## 3. نظام الخطوط `[CONFIRMED]`
- **العائلتان المعتمدتان:**
  - **Nunito** (`v3.602`) بأوزان: Light, Regular, Medium, SemiBold, Bold (`res/font/nunito_*.ttf`).
  - **Quicksand** (`v3.000` / `v3.006`) بأوزان: Light, Regular, Medium, SemiBold, Bold (`res/font/quicksand_*.ttf`).
- **تغطية العربية:** **لا توجد (`False`)** في جميع ملفات TTF العشرة — يجب إضافة خط عربي (مثل Cairo / Tajawal / IBM Plex Sans Arabic أو Noto Sans Arabic) عند إعادة بناء نسخة عربية.
- **أحجام النصوص الدقيقة في Compose (`sp`):** **`[UNVERIFIED]`** (تتطلب معاينة التطبيق الأصلي؛ القيم الموجودة في `resources.arsc` تخص AppCompat فقط مثل `14sp` لـ `abc_text_size_menu_header_material`).

## 4. الأيقونات والأصول البصرية `[CONFIRMED]`
- **نمط الأيقونات:** عائلة شعاعية موحّدة (نمط **Phosphor Icons**) تضم **68 أيقونة أساسية × 6 أوزان** (`thin`, `light`, `regular`, `bold`, `fill`, `duotone`)، اللون الافتراضي داخل XML هو `#FFFFFFFF` (يُلوَّن عبر `tint` في Compose).
- **أيقونات مستقلة:** `ic_channel_placeholder` (`24dp`), `ic_search` (`29dp`), `ic_settings` (`30×29dp`), `ic_chevron_down` (`18×6dp`), `ic_confetti_star` (`24dp`), `sample_avatar` (`150dp`).
- **شارات التقييم (`xxxhdpi`):** `IMDb`, `Metascore`, `Rotten Tomatoes` (Fresh, Rotten, Popcorn Good, Popcorn Bad), `TMDB`.
- **أيقونات الحسابات (`200×200`):** `Xtream`, `M3U`, `FTP`, `WebDAV`, `Put.io`, `ChillLink (CLP)`.
- **شعارات منصات البث (`200×200`):** متوفرة لـ `Apple`, `Disney`, `HBO`, `Hulu`, `Netflix`, `Prime`, `Shahid`, `Showtime`, `WatchIt` (بينما `Paramount` و`Peacock` فارغتان 0 بايت).
- **شارة Premium:** `res/drawable/premium_badge.webp` (`1051×311`, شفافية).

## 5. المسافات، الهوامش، الزوايا، الظلال `[UNVERIFIED]`
- جميع قيم `dimen` في `resources.arsc` (59 مدخلاً) هي قيم AppCompat افتراضية فقط (`16dp`, `24dp`, `48dp`, `56dp`, `2dp` إلخ).
- **لا توجد قيم `dp` أو `CornerRadius` أو `Elevation` خاصة بمكوّنات Chillio Compose داخل الموارد الثابتة** — لذلك يجب قياسها بصرياً من لقطات شاشة للتطبيق الأصلي قبل قفل نظام التصميم النهائي.

## 6. المكوّنات والشاشات المثبتة
- راجع التفاصيل الكاملة لكل شاشة من الـ 24 شاشة المثبتة في [`SCREEN_MAP.md`](./SCREEN_MAP.md) ومخطط التنقل في [`NAVIGATION_FLOW.md`](./NAVIGATION_FLOW.md).

## 7. الحركات والتفاعل `[CONFIRMED / PARTIAL]`
- **مؤكد:** Lottie Loading (`512×512` 30fps `Radio_02`, و`500×500` 25fps `Main Scene`)، انتقالات Compose `Fade` / `EnterExitTransition`، وإدارة تركيز D-Pad (`FocusRequester`, `BackHandler`).
- **يحتاج اختباراً ديناميكياً:** مدة ومنحنيات الحركة (`spring`/`tween`)، وتكبير البطاقات عند التركيز (`scale on focus`).
