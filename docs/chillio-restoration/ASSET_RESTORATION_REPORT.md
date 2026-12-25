# تقرير استعادة الأصول — Chillio IPTV Smart Player Pro 1.4.0

## 1. الأصول السليمة المستعادة والمستخدمة فعلياً
- **ملفات الحركة Lottie (`res/raw/`):**
  - `loading_animation.json` (33,143 بايت) — مفعّل الآن عبر `com.airbnb.android:lottie-compose:6.6.2` في `PulsingWaveLoader`.
  - `loading_animation_watchio.json` (3,498 بايت) — يُختار تلقائياً عند تفعيل سمة `AppTheme.WATCHIO` عبر `LocalChillioAppTheme`.
- **أيقونات التقييم (`res/drawable-nodpi/`):**
  - `rating_imdb.png`, `rating_tmdb.png`, `rating_metascore.png`
  - `rating_rottentomatoes_fresh.png`, `rating_rottentomatoes_rotten.png`, `rating_rottentomatoes_popcorn_good.png`, `rating_rottentomatoes_popcorn_bad.png` (أُضيفت خرائط `rotten`, `popcorn_good`, `popcorn_bad` داخل `ChillioRatingBadge`).
- **شعار التطبيق والحسابات والمزودين (`res/drawable-nodpi/`):**
  - `chillio_logo.png` (أصبح قابلاً للتركيز عبر D-pad ويعود إلى `Home`).
  - `account_clp.png`, `account_dav.png`, `account_ftp.png`, `account_m3u.png`, `account_putio.png`, `account_xtream.png`.
  - `media_provider_apple.png`, `media_provider_disney.png`, `media_provider_hbo.png`, `media_provider_hulu.png`, `media_provider_netflix.png`, `media_provider_prime.png`, `media_provider_shahid.png`, `media_provider_showtime.png`, `media_provider_watchit.png`.
  - `premium_badge.webp`.
- **الأيقونات المتجهة (`res/drawable/`):**
  - 234 مورد drawable (بما فيها `ic_lock_bold` و`ic_cloud_bold` و`ic_channel_placeholder` و`sample_avatar.xml`).
  - أُزيل اعتماد `compose-material-icons-extended` غير المستخدم لتقليل حجم البناء.
- **الخطوط:**
  - خطوط اللاتينية الأصلية `quicksand_*.ttf` و`nunito_*.ttf`.
  - الخط العربي `ibm_plex_sans_arabic_*.ttf` (SIL OFL 1.1) لتغطية اللغة العربية لأن خطوط Chillio الأصلية تحتوي 0 محارف عربية.

## 2. أصول لم تُختلق أو غائبة في المصدر المرجعي
- `media_provider_paramount.png` و`media_provider_peacock.png`: **0 بايت** في جميع الأرشيفات المرجعية (`Chillio1.zip`, `app.lumoslabs.chillio.zip`, `config.xhdpi/app.lumoslabs.chillio.apk`)، ولم يتم استبدالها بصور مزيفة.
- ألوان سمة `AndyCyber 🇺🇦`: غير موجودة كقيم hex واضحة دون فك ترجمة كامل، ولم تُختلق.
- `ThemeImageUrls` / `ThemeVideoUrls` داخل DEX تخص RevenueCat Paywalls وليست خلفيات سمات Chillio، لذلك لم تُستخرج أو تُستخدم كسمات.
- لم تُنسخ أي مكتبات أصلية `.so` تخص `libmpv` أو `FFmpeg`.

## 3. ملاحظة سلامة الأرشيف المرجعي
- يحتوي `Chillio1.zip` على 26 مدخلاً مقتطعاً (0 بايت رغم مرور CRC)، في حين أن `config.xhdpi/app.lumoslabs.chillio.apk` على فرع `backup-main-b9feecc` يحتوي جميع تلك المدخلات سليمة (بما فيها `xxhdpi/ic_launcher.png`).
