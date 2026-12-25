# المهام المكتملة — Chillio IPTV Smart Player Pro 1.4.0

| # | المجال | المهمة المكتملة | الملفات الرئيسية |
|---|---|---|---|
| 1 | الحماية | إنشاء الفرع الاحتياطي المحلي `backup/chillio-before-complete-restoration` على `6c64a82` دون المساس بـ `backup-main-b9feecc` | Git branch |
| 2 | الاعتمادات | إزالة `compose-material-icons-extended` غير المستخدم وإضافة `lottie-compose:6.6.2` و`commons-net` و`coil-compose` | `gradle/libs.versions.toml`, `build.gradle.kts` |
| 3 | الهوية البصرية | تشغيل Lottie الحقيقية (`loading_animation.json` / `loading_animation_watchio.json`) وإضافة `ChillioGlassSurface` الآمن | `Theme.kt`, `Components.kt` |
| 4 | الشريط العلوي والتقييمات | جعل الشعار قابلاً للتركيز ويعيد إلى `Home`، تمرير أفقي للألسنة في `20:9`/`21:9` وRTL، وربط أيقونات Rotten Tomatoes الكاملة | `Components.kt` |
| 5 | إزالة العلامة القديمة | استبدال النصوص الظاهرة `NovaStream`/`نوفاستريم` بـ `Chillio IPTV Smart Player v1.4.0` ومطابقة **272** مفتاح EN/AR دون تكرار | `values/strings.xml`, `values-ar/strings.xml` |
| 6 | الإقلاع والملفات الشخصية | حل سباق الإقلاع البارد، تطبيق `autoSelectProfileId` مع احترام PIN، وإضافة تعديل/حذف/تغيير PIN للملفات الشخصية | `MainActivity.kt`, `ProfileRepository.kt`, `ProfilesScreen.kt` |
| 7 | بروتوكولا FTP وWebDAV | إنشاء `FtpDataSource.kt` بـ Kotlin خالص (`Apache Commons Net`) وتوجيه `ftp://` وWebDAV Basic Auth عبر `AccountRepository.buildPlaybackAuth` دون `libmpv`/FFmpeg | `FtpDataSource.kt`, `Media3PlayerEngine.kt`, `AccountRepository.kt` |
| 8 | المشغل والترجمة | تطبيق `CaptionStyleCompat` حي، محرر نمط الترجمة، تحميل ترجمة خارجية (`SRT`/`ASS`/`VTT`)، وربط `Auto Frame Rate` | `Models.kt`, `VideoPlayerEngine.kt`, `Media3PlayerEngine.kt`, `PlayerScreen.kt` |
| 9 | الحلقة التالية والإحصائيات | إضافة `Next Episode` مع عد تنازلي و`Play Now`/`Cancel`، وتوسيع `Stats Overlay` بـ `videoFps` و`audioCodecName` و`droppedFrames` | `PlayerScreen.kt`, `MainActivity.kt`, `VodScreens.kt` |
| 10 | دليل البث المباشر وMulti-View | ترقية `LivePlayerGuideDrawer` بـ EPG Now/Next والفلاتر وشعارات القنوات، وترقية `Multi-View` بطابور نقل وحذف وتبديل (حد قناتين) | `EpgRepository.kt`, `PlayerScreen.kt` |
| 11 | التحكم عن بُعد وRTL | إضافة `ChillioPrimaryButton`/`ChillioOutlinedButton` وحلقات تركيز OSD وSeekbar بأسهم معكوسة في RTL وشرائح سفلية قابلة للتمرير | `Components.kt`, `PlayerScreen.kt`, `OnboardingScreens.kt` |
| 12 | الإضافة وM3U VOD | إضافة اختيار ملف `M3U_FILE` عبر `OpenDocument`، تصنيف الأفلام في `M3uStreamingParser`، وتصحيح QR إلى `https://chillio.app` | `M3uStreamingParser.kt`, `AccountRepository.kt`, `OnboardingScreens.kt` |
| 13 | الإعدادات والنسخ الاحتياطي | إضافة إدارة المحتوى (`hiddenCategoryIds`) وتصفية شاملة، تعديل الحساب وعرض الانتهاء والاتصالات، إدارة مصادر EPG، اختيار المشغل الخارجي، SAF للنسخ الاحتياطي، وفحص التحديثات الفعلي عبر GitHub API | `SettingsScreen.kt`, `HomeScreen.kt`, `LiveScreen.kt`, `VodScreens.kt`, `EpgScreen.kt` |
| 14 | الاختبارات والتحقق الساكن | توسيع `M3uStreamingParserTest.kt`، إضافة `PlaybackModelsDefaultsTest.kt`، واجتياز الفحص الساكن الكامل بصفر أخطاء | `core/network`, `core/player-api` |
