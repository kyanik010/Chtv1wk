# سجل التنفيذ — استعادة Chillio IPTV Smart Player Pro 1.4.0

- **المستودع:** `https://github.com/kyanik010/Chtv1wk`
- **فرع التطوير:** `challllllll1`
- **الـ Commit الأساسي قبل التعديلات:** `6c64a82e0d890fc4a39d2d060a0d4303b91ea90a`
- **فرع الحماية الاحتياطي المحلي:** `backup/chillio-before-complete-restoration` (`6c64a82e0d890fc4a39d2d060a0d4303b91ea90a`)
- **الفرع المرجعي الأصلي (لم يُمس):** `backup-main-b9feecc` (`b9feecc5ca4e0568c6f127f7152e12b24e16a3a1`)
- **الاستثناء المطلق:** لم يُضف أو يُبنَ أو يُستعَد أي ملف أو اعتماد يتعلق بـ `libmpv` أو `libmpv.so` أو `libavcodec.so` أو `libavformat.so` أو `libavutil.so` أو FFmpeg.

## ملخص المراحل المنفذة

1. **التحقق من المراجع وإنشاء نسخة الحماية:**
   - التحقق من الفروع والأصول المرجعية والأرشيفات الأصلية ومراجعة تقارير التدقيق الجنائي الـ 13 داخل `docs/chillio-forensic-audit/`.
   - إنشاء الفرع الاحتياطي المحلي `backup/chillio-before-complete-restoration` على `6c64a82`.
   - التحقق عبر Maven Central من توفر `com.airbnb.android:lottie-compose:6.6.2` (`HTTP/2 200`).

2. **تحديث Gradle والنماذج والمستودعات:**
   - إزالة الاعتماد غير المستخدم `compose-material-icons-extended` وإضافة `lottie-compose:6.6.2` و`commons-net` (في `:core:player-media3`) و`:core:player-api` (في `:feature:vod` و`:feature:settings`) و`:data:epg` (في `:feature:player`) و`coil-compose` (في `:feature:player`) و`androidx.activity.compose` (في `:feature:onboarding`).
   - توسيع `Models.kt`: `SubtitleStyle.bottomPaddingFraction`، و`AppPreferences.hiddenCategoryIds`، و`PlaybackRequest` (`serverId`, `seriesId`, `currentEpisodeId`, `headers`).
   - توسيع `VideoPlayerEngine.kt`: `PlaybackStats` (`audioCodecName`, `videoFps`)، و`PlaybackUiSnapshot` (`subtitleStyle`, `externalSubtitleUri`)، والطرق `setExternalSubtitle`, `setAutoFrameRateEnabled`, `setFtpCredentials`.
   - توسيع `EpgDatabase.kt` / `EpgRepository.kt`: إضافة `deleteSource` و`getNowAndNextMap`.
   - توسيع `M3uStreamingParser.kt`: إضافة `M3uEntryType` (`LIVE` / `MOVIE`) وتمييز الأفلام في M3U وتوجيهها تلقائياً في `AccountRepository.kt`.
   - توسيع `AccountRepository.kt`: إضافة `PlaybackAuth` و`buildPlaybackAuth` (ترويسات Basic Auth لـ WebDAV وبيانات FTP من `EncryptedCredentialStore`) و`updateAccountMetadata`.
   - توسيع `ProfileRepository.kt`: إضافة `updateProfile` و`changeProfilePin` و`deleteProfile` و`clearAutoSelectIfInvalid` و`toggleHiddenCategory` و`toggleItemInFolder`.

3. **محرك التشغيل ودعم FTP/WebDAV دون libmpv/FFmpeg:**
   - إنشاء `FtpDataSource.kt` بلغة Kotlin خالصة فوق `Apache Commons Net` (`FTPClient`، الوضع السلبي الثنائي، دعم الاستئناف عبر `REST`، إغلاق نظيف، استبدال رمز الخطأ بـ `PlaybackException.ERROR_CODE_IO_UNSPECIFIED`).
   - تحديث `Media3PlayerEngine.kt` بـ `SchemeRoutingDataSource` لتوجيه `ftp://` إلى `FtpDataSource` و`http/https` إلى `OkHttpDataSource` مع ترويسات WebDAV، و`User-Agent` الافتراضي `"Chillio/1.4.0 (Android; Media3)"`، ودعم الترجمة الخارجية (`SRT`/`ASS`/`VTT`)، و`Auto Frame Rate`، وإحصائيات `videoFps` و`audioCodecName` و`droppedFrames`.

4. **نظام التصميم والهوية البصرية والترجمة:**
   - تحديث `Theme.kt` بإضافة `LocalChillioAppTheme`.
   - تحديث `Components.kt`:
     - تشغيل `LottieAnimation` الحقيقية داخل `PulsingWaveLoader` باستخدام `res/raw/loading_animation.json` و`loading_animation_watchio.json` حسب السمة مع fallback سلس.
     - إضافة `ChillioGlassSurface` بـ `Modifier.blur` الآمن (API 31+ فقط وعلى طبقة الخلفية الزخرفية، دون تمويه الفيديو أو النص).
     - إضافة `ChillioPrimaryButton` و`ChillioOutlinedButton` بحلقات تركيز D-pad وتكبير `1.05f` وارتفاع `>=48.dp`.
     - جعل شعار `ChillioBrandLogo` في `ChillioTopTabBar` قابلاً للتركيز ويعيد إلى `Home` مع تمرير أفقي للألسنة للشاشات الضيقة `20:9`/`21:9` وRTL العربي.
     - ربط بقية أيقونات تقييم Rotten Tomatoes (`rotten`, `popcorn_good`, `popcorn_bad`) وإضافة `ChillioExternalPlaybackDialog` المشترك.
   - تحديث `values/strings.xml` و`values-ar/strings.xml` ليصبحا **272 مفتاحاً متطابقاً 100%** دون تكرار ودون نصوص مرئية قديمة (`NovaStream` / `نوفاستريم`).

5. **شاشات التطبيق:**
   - `MainActivity.kt`: حل سباق الإقلاع البارد (`AppPreferences?` و`List<Profile>?`)، تفعيل `autoSelectProfileId` مع احترام PIN، توسيع `Route.Player` بـ `serverId`/`seriesId`/`currentEpisodeId`، تمرير `epgRepository` للمشغل، وربط `onLogoClick`.
   - `PlayerScreen.kt`: ربط `buildPlaybackAuth` (WebDAV/FTP)، تطبيق `CaptionStyleCompat` على `PlayerView.subtitleView`، محرر نمط الترجمة + اختيار ملف ترجمة خارجي، `Next Episode` مع عد تنازلي و`Play Now`/`Cancel`، تحديث `Stats Overlay`، ترقية `LivePlayerGuideDrawer` بـ EPG Now/Next والفلاتر وشعارات القنوات، ترقية `Multi-View` بطابور إدارة (`Move Up/Down/First/Last/Remove/Remove All/Swap/Close`) بحد أقصى قناتين متزامنتين، وتحسين التركيز D-pad والـ OSD في الشاشات العرضية وRTL.
   - `OnboardingScreens.kt`: تغيير رابط QR إلى `https://chillio.app`، إضافة `OpenDocument` لاختيار ملف `M3U_FILE`، تركيز الزر الرئيسي وأزرار `ChillioPrimaryButton`/`ChillioOutlinedButton`.
   - `ProfilesScreen.kt`: إضافة حوارات التعديل وتغيير/مسح PIN والحذف (مع منع حذف آخر ملف شخصي).
   - `HomeScreen.kt`: تمرير `serverId`، استخدام `Locale.US`، تقليص ارتفاع الهيرو في الشاشات القصيرة (`<460dp`)، وتصفية `hiddenCategoryIds`.
   - `LiveScreen.kt`: تمرير `serverId` وتصفية `hiddenCategoryIds` على التصنيفات والقنوات.
   - `EpgScreen.kt`: تمرير `serverId` وإظهار حالة `epg_no_programs` عند عدم وجود برامج للقناة.
   - `VodScreens.kt`: إعادة استخدام `ChillioExternalPlaybackDialog` المشترك، استخدام `Locale.US`، تصفية `hiddenCategoryIds`، وتمرير `serverId`/`seriesId`/`currentEpisodeId`.
   - `SearchScreen.kt`: تمرير `serverId` واستخدام `DsR.string.search_epg_results`.
   - `SettingsScreen.kt`: إزالة النصوص الثابتة، إضافة إدارة المحتوى (`hiddenCategoryIds`)، تعديل الحساب وعرض الانتهاء والاتصالات والحالة، إدارة مصادر EPG (إضافة/مزامنة/حذف)، اختيار المشغل الخارجي، تصدير/استيراد النسخة الاحتياطية عبر SAF (`CreateDocument`/`OpenDocument`)، وفحص التحديثات الفعلي عبر GitHub Releases API (دون قيم مزيفة).

6. **الاختبارات والتحقق الساكن:**
   - إضافة اختبار تصنيف `LIVE` vs `MOVIE` في `M3uStreamingParserTest.kt`.
   - إنشاء `PlaybackModelsDefaultsTest.kt` في `:core:player-api`.
   - تشغيل مدقق Python شامل نجح بنسبة 100% (0 أخطاء، 0 تحذيرات).
