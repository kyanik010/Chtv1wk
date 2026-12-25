# تقرير استعادة مشغل الفيديو — Chillio IPTV Smart Player Pro 1.4.0

## 1. السياسة المعمارية والالتزام بالاستثناء
- **المحرك الأساسي:** `Media3 / ExoPlayer 1.5.1` (`:core:player-media3`).
- **وحدة `:core:player-mpv`:** بقيت كواجهة/stub كما هي تماماً دون أي استعادة أو بناء لـ `libmpv` أو `libmpv.so` أو `libavcodec.so` أو `libavformat.so` أو `libavutil.so` أو FFmpeg.

## 2. ما تم استعادته وترقيته فعلياً في `:core:player-media3` و`:feature:player`
1. **دعم `FTP` و`WebDAV` بـ Kotlin خالص:**
   - إنشاء `FtpDataSource.kt` فوق `Apache Commons Net` (`FTPClient`): وضع ثنائي سلبي (`PASV`)، دعم الاستئناف/القفز (`REST` عند `dataSpec.position > 0`)، مهلة اتصال صريحة، وإغلاق آمن للتيار والاتصال.
   - إضافة `SchemeRoutingDataSource` داخل `Media3PlayerEngine.kt` لتوجيه `ftp://` إلى `FtpDataSource` و`http/https` إلى `OkHttpDataSource` مع ترويسات `Authorization: Basic ...` لـ WebDAV القادمة من `AccountRepository.buildPlaybackAuth(serverId)` (دون تمرير كلمات مرور في `NavArgs`).
   - استخدام `User-Agent` افتراضي: `"Chillio/1.4.0 (Android; Media3)"`.
2. **الترجمة وتنسيقها الحي:**
   - ربط `SubtitleStyle` (`fontSizeSp`, `textColorArgb`, `backgroundAlpha`, `bold`, `bottomPaddingFraction`) بـ `PlayerView.subtitleView` عبر `CaptionStyleCompat` و`setFractionalTextSize` و`setBottomPaddingFraction`.
   - إضافة نافذة تعديل نمط الترجمة وحفظها في `DataStore` (`profileRepository.updatePreferences`).
   - إضافة منتقي ملف ترجمة خارجي (`ActivityResultContracts.OpenDocument` لملفات `SRT`/`ASS`/`VTT`) مرتبط بـ `primaryEngine.setExternalSubtitle(...)`.
3. **الحلقة التالية (Next Episode):**
   - تحميل حلقات المسلسل عبر `accountRepository.observeSeriesEpisodes(serverId, seriesId)`، حساب الحلقة التالية عبر المواسم، إظهار بطاقة Overlay قبل النهاية أو عند `isEnded` مع عد تنازلي يحترم `autoPlayNextEpisode` و`autoPlayCountdownSeconds`، وأزرار `Play` و`Cancel` قابلة للتركيز بـ D-pad.
4. **إحصائيات التشغيل الحقيقية (Stats Overlay):**
   - عرض الدقة ومعدل البت وترميز الفيديو وترميز الصوت (`audioCodecName`) ومعدل الإطارات (`videoFps` بـ `Locale.US`) والإطارات المسقطة (`droppedFrames`) ومستوى الـ Buffer واسم المحرك.
5. **دليل البث السريع (`LivePlayerGuideDrawer`):**
   - تحميل `now/next` من `EpgRepository.getNowAndNextMap()` عند فتح الدرج.
   - فلاتر فئات (`All`, `4K`, `Favorites`, فئات IPTV المخفية مستثناة)، شعار القناة عبر Coil `AsyncImage` مع `ic_channel_placeholder`، شارة القناة النشطة، وتركيز D-pad عند الفتح.
6. **Multi-View المتطور:**
   - حد أقصى آمن: **قناتان متزامنتان** لتجنب استنزاف `MediaCodec`.
   - طابور قنوات Multi-View مع أزرار: `Move First`, `Move Up`, `Move Down`, `Move Last`, `Remove Channel`, `Remove All`, `Swap Primary & Secondary`, وإغلاق البث الثانوي.
7. **التحكم عن بُعد وRTL والعرض الضيق (`20:9`/`21:9`):**
   - أزرار `OsdIconButton` و`PlayerChipAction` بحلقة تركيز وتكبير، إعادة تركيز زر التشغيل/الإيقاف عند أي إظهار للـ OSD، Seekbar قابل للتحكم بالأسهم مع عكس الاتجاه في RTL، وتمرير أفقي لشرائح التحكم السفلية لمنع أي قص.
   - إعادة استخدام `ChillioExternalPlaybackDialog` المشترك بدلاً من التكرار مع `VodScreens.kt`.
   - ربط `prefs.player.autoFrameRateOnTv` بـ `primaryEngine.setAutoFrameRateEnabled(...)`.
