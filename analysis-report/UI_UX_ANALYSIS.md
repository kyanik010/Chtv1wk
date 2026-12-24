# تحليل التصميم والواجهات (UI/UX & Assets Analysis) — Chillio 1.4.0

> جميع البيانات مستخرجة مباشرةً من بايتات ملفات `res/` و`config.xhdpi/` و`resources.arsc` و`res/raw/*.json` و`classes.dex`. لا توجد أي قيم مخمّنة.

## 1. الخلاصة الجوهرية حول نظام الواجهة `[CONFIRMED]`
- التطبيق مبني بالكامل بـ **Jetpack Compose** (`androidx.compose.*` 1.10.3 + `material3` 1.4.0 + `tv-foundation` 1.0.0 + `tv-material` 1.1.0).
- **الدليل القاطع:** لا يوجد **أي** ملف Layout XML مخصّص في `res/layout/` — جميع الـ 10 تخطيطات هي تخطيطات AppCompat افتراضية (`abc_*`, `select_dialog_*`).
- جميع الألوان الـ 49 وجميع الأبعاد الـ 59 في `resources.arsc` هي موارد AppCompat/Material افتراضية؛ أي أن **الهوية البصرية الفعلية مُعرّفة بالكامل برمجياً داخل كود Compose**.

## 2. تحليل الصور النقطية (72 ملف صورة إجمالاً) `[CONFIRMED]`
- **34 صورة** تابعة لـ AppCompat وGoogle Play (`abc_*`, `common_google_*`).
- **38 صورة** تابعة للتطبيق (منها **2 فارغة 0 بايت** و`icon.png` نسخة مطابقة لـ `ic_launcher.png`):

### أ. شعارات التطبيق والهوية
| المسار | النوع | الأبعاد | الشفافية | الحجم | الألوان السائدة المستخرجة |
|---|---|---|---|---:|---|
| `config.xhdpi/res/drawable-xhdpi-v4/chillio_logo.png` | PNG (Indexed 8-bit, 23 لوناً) | `1280×768` | نعم | `14,654 B` | أبيض `#FFFFFF` مع شفافية |
| `icon.png` / `res/mipmap-xxxhdpi-v4/ic_launcher.png` | PNG (RGB 8-bit) | `192×192` | لا | `36,509 B` | كحلي/نيلي داكن متدرج: `#1C1C4C`, `#1C1048`, `#1C1448`, `#202050`, `#385070`, `#28305C` |
| `res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi}-v4/ic_launcher.png` | PNG (RGB 8-bit) | `48²`–`144²` | لا | `3.6–22.8 KB` | نسخ الكثافة المتعددة للأيقونة |
| `res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}-v4/app_banner.png` | PNG (RGB 8-bit) | `320×180`–`1280×720` | لا | `52.4–575.9 KB` | شعار أبيض `#FCFCFC` فوق خلفية نيلية داكنة `#1C1C4C`, `#1C2050`, `#344C70` |
| `res/drawable/premium_badge.webp` | WebP (VP8X) | `1051×311` | نعم | `34,848 B` | شارة Premium |

### ب. أيقونات أنواع الحسابات (6 صور — `200×200`, PNG شفاف)
- `account_clp.png` (ChillLink Protocol — `1,340 B`)
- `account_dav.png` (WebDAV — `6,780 B`)
- `account_ftp.png` (FTP — `4,896 B`)
- `account_m3u.png` (M3U — `5,976 B`)
- `account_putio.png` (Put.io — `8,875 B`)
- `account_xtream.png` (Xtream Codes — `7,946 B`)

### ج. شعارات منصات البث / المزوّدين (11 ملفاً — `200×200`, PNG شفاف)
- متوفرة (9): `apple` (`1,095 B`), `disney` (`5,516 B`), `hbo` (`30,653 B`), `hulu` (`728 B`), `netflix` (`3,529 B`), `prime` (`1,855 B`), **`shahid`** (`1,308 B`), `showtime` (`1,689 B`), **`watchit`** (`8,686 B`).
- **فارغة 0 بايت (2) `[CONFIRMED]`:** `media_provider_paramount.png` و`media_provider_peacock.png`.
- *ملاحظة:* وجود شعاري **Shahid** و**WATCH IT** يؤكد دعم عرض شعارات منصات عربية في بيانات الاكتشاف/التصفية، رغم غياب ملفات الترجمة العربية في الموارد.

### د. شارات التقييم (7 صور — `res/drawable-xxxhdpi-v4/`)
- `rating_imdb.png` (`300×300`), `rating_metascore.png` (`300×300`), `rating_rottentomatoes_fresh.png` (`300×300`), `rating_rottentomatoes_rotten.png` (`300×300`), `rating_rottentomatoes_popcorn_good.png` (`228×300`), `rating_rottentomatoes_popcorn_bad.png` (`300×300`), `rating_tmdb.png` (`417×300`).

## 3. تحليل الأيقونات الشعاعية (Vector Drawables) `[CONFIRMED]`
- إجمالي ملفات XML داخل `res/drawable*`: **469 ملفاً** (`432` `<vector>`, `11` `<selector>`, `7` `<shape>`, `5` `<inset>`, `4` `<layer-list>`, `4` `<animated-vector>`, `2` `<animated-selector>`, `2` `<transition>`, `2` `<ripple>`).
- **أيقونات التطبيق المخصّصة: 416 ملفاً** تتكوّن من:
  - **68 أيقونة أساسية × 6 أنماط/أوزان** (نمط مكتبة **Phosphor Icons**): `_thin`, `_light`, `_regular`, `_bold`, `_fill`, `_duotone`.
  - أبرز الفئات: أسهم التنقل (`ic_arrow_*`, `ic_caret_right`)، المستخدم والملفات الشخصية (`ic_user_circle*`, `ic_user_switch`, `ic_folder_user`)، الشبكة (`ic_wifi_high/low/none/slash`)، التشغيل والوسائط (`ic_play`, `ic_pause`, `ic_fast_forward_circle`, `ic_closed_captioning`, `ic_waveform`, `ic_television`, `ic_broadcast`)، التنظيم (`ic_folder`, `ic_folder_plus`, `ic_grid_four`, `ic_squares_four`, `ic_layout`, `ic_push_pin`, `ic_sliders_horizontal`, `ic_heart`, `ic_star`, `ic_star_four`)، الحسابات والمتجر والروابط (`ic_qr_code`, `ic_link`, `ic_plugs_connected`, `ic_cloud`, `ic_storefront`, `ic_amazon_logo`, `ic_google_play_logo`, `ic_discord_logo`)، النظام (`ic_gear`, `ic_lock`, `ic_eye`, `ic_eye_slash`, `ic_translate`, `ic_paint_brush`, `ic_trash`, `ic_pencil_simple`, `ic_warning_circle`, `ic_info`, `ic_prohibit`).
  - **7 ملفات بدون لاحقة وزن:** `ic_channel_placeholder.xml` (`24dp`), `ic_chevron_down.xml` (`18×6dp`), `ic_confetti_star.xml` (`24dp`), `ic_search.xml` (`29dp`), `ic_settings.xml` (`30×29dp`), `sample_avatar.xml` (`150dp`, متعددة الألوان `#FF7E25`, `#0070CF`, `#00BBC4`, `#154A87`, `#F9B0A1`, `#EBEBEB`, `#AC5B0F`), `tooltip_frame_dark.xml` (`shape`).
  - *(ملاحظة تكرار: `ic_wifi_none_duotone.xml` و`ic_wifi_none_fill.xml` متطابقان تماماً بـ SHA-256.)*

## 4. تحليل الألوان (مع التمييز بين المؤكد والمستخرج من البايت كود)
### أ. ألوان مؤكدة من الموارد `[CONFIRMED]`
- **خلفية التطبيق والنافذة (`Theme.Chillio`):** `#FF000000` (أسود نقي `@android:color/black`).
- **الأيقونة والبانر (`icon.png`, `app_banner.png`):** تدرّج كحلي/نيلي داكن `#1C1C4C`, `#1C1048`, `#1C1448`, `#202050`, `#344C70`, `#385070`, مع أبيض `#FCFCFC`.
- **حركات التحميل Lottie:**
  - `loading_animation.json`: `#BD10E0` (بنفسجي/أرجواني) و`#000000`.
  - `loading_animation_watchio.json`: `#FACD6E` (ذهبي دافئ).
- **لون وحيد كنص HEX داخل `classes.dex`:** `#a1d6ca`.

### ب. ثوابت ألوان Jetpack Compose (`const-wide 0x00000000FFRRGGBB`) في `classes.dex` `[STRONGLY SUPPORTED — ربط كل لون بدوره الدقيق UNVERIFIED]`
تم رصد **83 لوناً ثابتاً فريداً** (`560` مرجعاً) أبرزها:
- **الأساسية والمتكررة:** `#FFFFFFFF` (440x), `#FFFF3E6A` (13x — وردي/ماجنتا بارز)، `#FFFFCC00` (12x — ذهبي)، `#FF000000` (4x), `#80000000` (3x — شفاف 50%).
- **ألوان نظام شبيهة بـ Apple HIG (مؤشر قوي على جذور التطبيق من tvOS/iOS):** `#FFFF3B30` / `#FFFF453A` (أحمر)، `#FF34C759` / `#FF30D158` (أخضر)، `#FF007AFF` / `#FF0A84FF` (أزرق)، `#FFFFD60A` (أصفر)، `#FF8E8E93` (رمادي).
- **ثيمات التطبيق المؤكد وجودها بالاسم في `classes.dex`:** `Midnight`, `Forest`, `Lavender Dream` (مع مجموعات ألوان داكنة وباستيل مطابقة مثل `#FF191A1F`, `#FF1D1D1D`, `#FF050504`, `#FF2F3E46`, `#FF4A4E69`, `#FF3A3541`, `#FF84A98C`, `#FFA8CD9F`, `#FFAC92B4`, `#FF706993`, `#FFFACD6E`).

## 5. تحليل الخطوط (`res/font/`) ودعم العربية `[CONFIRMED]`
| الملف | العائلة | الوزن | الإصدار | الحجم | دعم الحروف العربية (`cmap`) |
|---|---|---|---|---:|---|
| `nunito_light.ttf` | Nunito | Light | 3.602 | 39,280 B | **لا (`False`)** |
| `nunito_regular.ttf` | Nunito | Regular | 3.602 | 39,288 B | **لا (`False`)** |
| `nunito_medium.ttf` | Nunito | Medium | 3.602 | 39,332 B | **لا (`False`)** |
| `nunito_semibold.ttf` | Nunito | SemiBold | 3.602 | 39,380 B | **لا (`False`)** |
| `nunito_bold.ttf` | Nunito | Bold | 3.602 | 39,240 B | **لا (`False`)** |
| `quicksand_light.ttf` | Quicksand | Light | 3.000 | 97,096 B | **لا (`False`)** |
| `quicksand_regular.ttf` | Quicksand | Regular | 3.000 | 95,440 B | **لا (`False`)** |
| `quicksand_medium.ttf` | Quicksand | Medium | 3.000 | 94,616 B | **لا (`False`)** |
| `quicksand_semibold.ttf` | Quicksand | SemiBold | 3.006 | 34,496 B | **لا (`False`)** |
| `quicksand_bold.ttf` | Quicksand | Bold | 3.000 | 96,204 B | **لا (`False`)** |

**النتيجة:** لا يوجد **أي خط عربي مدمج**. عند عرض محتوى عربي، يعتمد النظام على خط Android الاحتياطي (Fallback Font).

## 6. الحركة والتأثيرات (Animations & Transitions) `[CONFIRMED / PARTIAL]`
- **Lottie Compose** (`com.airbnb.lottie` — ثبت في `classes.dex` مع `LottieAnimationSizeElement`):
  - `res/raw/loading_animation.json`: Lottie `5.7.0`, `512×512`, `30fps`, `150` إطاراً (5 ثوانٍ)، `8` طبقات (`Radio_02`, `Line Waves`, `Waves`, `Avatar "Border"`).
  - `res/raw/loading_animation_watchio.json`: Lottie `5.7.0`, `500×500`, `25fps`, `150` إطاراً (6 ثوانٍ)، طبقة واحدة (`Shape Layer 11`).
- **تحريك Compose المؤكد في `classes.dex`:** `EnterTransition: Fade`, `ExitTransition.KeepUntilTransitionsFinished`, `EnterExitTransition`.
- **حركات XML (16 ملفاً في `res/anim/`):** جميعها حركات AppCompat القياسية (مربعات الاختيار، الراديو، النوافذ المنبثقة `abc_popup_*`).
- **القياسات الدقيقة للانتقالات (spring/tween/focus scale):** **`[UNVERIFIED]`** — تتطلب اختباراً ديناميكياً على التطبيق الأصلي.
