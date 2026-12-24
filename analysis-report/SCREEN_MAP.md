# خريطة شاشات التطبيق (Screen Map) — Chillio 1.4.0

> جميع الشاشات أدناه مُثبتة بأدلة مباشرة من `classes.dex` و`resources.arsc` و`AndroidManifest.xml`. لا توجد أي شاشة مخترعة؛ أما تفاصيل التخطيط الدقيق بالبكسل والهوامش وحالات التركيز الفعلي فهي **`[UNVERIFIED]`** وتحتاج تشغيل التطبيق الأصلي.

## 1. جدول الشاشات المكتشفة والمثبتة

| # | الشاشة / المكوّن | الدليل المباشر (المصدر) | النوع / الارتباط | العناصر والبيانات المثبتة | الحالة |
|---|---|---|---|---|---|
| 1 | **General Onboarding / Beta Onboarding** | نصوص `general_onboarding_*` و`beta_onboarding_*` + `GeneralOnboarding` + `BetaOnboardingState` | شاشة تعريفية أولية | تحذير عدم توفير محتوى، شرح Premium، إدارة عبر `account.chillio.app`، رمز QR لزيارة `chillio.app` | `[CONFIRMED]` |
| 2 | **Welcome Setup** | `welcome_setup_title/subtitle/add_account` | شاشة ترحيب فارغة | زر "Add Account" لبدء الربط | `[CONFIRMED]` |
| 3 | **Add Account (اختيار البروتوكول وربط الحساب)** | `add_account_*` (Xtream, M3U, FTP, WebDAV, Put.io, ChillLink, Managed, Link by Phone, Chillio Account) + `account_*.png` | شاشة + نماذج إدخال | أقسام: Chillio, IPTV Protocols, Cloud Protocols, Services, Managed؛ حقول URL/Username/Password/Nickname؛ دمج الحسابات الموجودة + Passcode | `[CONFIRMED]` |
| 4 | **Link by Phone / QR Scan** | `ui.features.addaccount.linkscan.{ScanToken,SignedEnvelope}` + `v1/devices/link-requests/{code}` + `ZXing` + `ic_qr_code_*` | شاشة ربط عبر QR | رمز QR + رابط `account.chillio.app/link?code=` | `[CONFIRMED]` |
| 5 | **Who's Watching? (اختيار الملف الشخصي)** | `who_watching_*`, `switch_profiles_*`, `manage_profile_*`, `auto_select_profile_*` | شاشة ملفات شخصية | اختيار ملف، تعديل، حذف، تثبيت (Auto Select)، Passcode | `[CONFIRMED]` |
| 6 | **Grid Avatars Screen (اختيار الصورة الرمزية)** | **`GridAvatarsScreen`** في `classes.dex` + `v1/avatars` + `AvatarCollectionResponse` + `sample_avatar.xml` | شاشة شبكة صور | أقسام صور رمزية، شروط فتح الصور (`UnlockCriteria`) | `[CONFIRMED]` |
| 7 | **Home Screen (الشاشة الرئيسية والتبويبات)** | **`HomeScreen back to top bar`**, **`HomeScreen initial tabs`**, `home_live`, `home_movies`, `home_shows`, `home_tv_guide`, `TabBarLayoutPreference` | شاشة رئيسية مع شريط تبويب علوي + `DrawerSplitView` | تبويبات قابلة للتخصيص (`settings_tab_layout`): Live / Movies / Shows / TV Guide + أقسام `section_*` | `[CONFIRMED]` |
| 8 | **Live Screen (البث المباشر)** | **`LiveScreen first channel`**, **`LiveScreen navigate to drawer`**, **`LiveScreen restore focus`**, `live_section_*`, `DrawerSplitView` | شاشة بث مباشر مع قائمة جانبية | أقسام: All Live Streams, 4K HDR, Favorites, Recently Added, Recently Watched + فئات IPTV + `Manage Content` | `[CONFIRMED]` |
| 9 | **TV Guide / EPG (دليل البرامج)** | **`TVGuide Screen:`**, **`TVGuide LazyColumn focus`**, `TVGuide.load`, `guide_program_*`, `chillio_epg_info.db` | شاشة دليل برامج + **معاينة Thumbnail** | شبكة قنوات وبرامج، أوقات البدء والانتهاء والمدة المتبقية، تنقل بالتركيز بين البرنامج والصورة المصغّرة (`program→thumbnail`) | `[CONFIRMED]` |
| 10 | **Movies & TV Shows Discovery** | `section_all_movies`, `section_all_shows`, `section_trending_this_week`, `section_popular_*`, `section_collections`, `section_seasonals`, `section_christmas`, `section_halloween`, `section_damn_old`, `section_unrecognized` | شاشات/تبويبات استكشاف | صفوف بوسترات، فلاتر (Genre, Origin, Platform, Rating, Language)، ترتيب (Alphabetical, Date Added, Date Released, IPTV Provider) | `[CONFIRMED]` |
| 11 | **Movie / TV Show Details** | `movie_details_*`, `tvshow_details_*`, `MediaDetailsStylePreference`, `rating_*.png`, `media_creator_prefix`, `media_star_prefix`, `media_director` | شاشة تفاصيل | تقييمات (IMDb, Metascore, Rotten Tomatoes Fresh/Rotten/Popcorn, TMDB)، طاقم العمل، مواسم وحلقات، تشغيل، Watchlist، Mark as Watched، تريلر YouTube | `[CONFIRMED]` |
| 12 | **Continue Watching Screen** | **`ContinueWatchingScreen: playbackURL=...`** | قسم/شاشة متابعة المشاهدة | استخراج إطار فيديو مصغّر (`frame extraction`)، حساب الثواني المشاهدة/الكلية | `[CONFIRMED]` |
| 13 | **Search Screen** | `search_placeholder`, `search_section_*` (Live, Movies, Shows), `searching` | شاشة بحث | بحث عبر القنوات والأفلام والمسلسلات | `[CONFIRMED]` |
| 14 | **Video Player (المدمج) + Guide Drawer** | **`LivePlayerGuideDrawer`**, `player_audio`, `player_subtitles`, `player_next_*`, `player_continue_*`, `player_error_*`, `RetryActivePlayer`, `FallbackToNextPlayer`, `MPVLib`, `ExoPlayer` | مشغل فيديو (Media3 + libmpv) | تحكم بالصوت/الترجمة/نسبة العرض/تشغيل الحلقة التالية/إعادة الاتصال + قائمة دليل جانبية أثناء البث المباشر | `[CONFIRMED]` |
| 15 | **Multi-View (تعدد الشاشات)** | `multiview_close_*`, `multiview_move_*` (Up/Down/First/Last), `multiview_remove_*` | وضع/شاشة عرض متعددة القنوات | إعادة ترتيب القنوات، إزالة قناة، إزالة الكل، إغلاق الوضع | `[CONFIRMED]` |
| 16 | **External Playback Screen** | **`ExternalPlaybackScreen:`** + `<queries>` | شاشة/جسر تشغيل خارجي | تمرير رابط البث إلى VLC / MX Player / Just Player / mpv-android | `[CONFIRMED]` |
| 17 | **Settings (الإعدادات الرئيسية والفرعية)** | `settings_*` (أكثر من 70 مفتاحاً) | قوائم إعدادات متعددة | Profile, Accounts, Manage Content, Filters, Sorting, Tab Layout, Top Shelf, Theme (`Midnight`/`Forest`/`Lavender Dream`), Player Preferences (75 مفتاحاً!), Language, OpenSubtitles, Trakt, EPG, Updates, Discord, Terms/Privacy | `[CONFIRMED]` |
| 18 | **Account Settings & EPG Sources** | `account_settings_*`, `epg_source_*`, `manage_account_*` | شاشات إدارة حساب IPTV/سحابي | عرض الحالة/الانتهاء/الاتصالات/المساحة، تعديل Nickname/URL/Username/Password/User-Agent، مصادر EPG، حذف الحساب | `[CONFIRMED]` |
| 19 | **OpenSubtitles & Put.io Auth** | `opensubtitles_*`, `putio_auth_*` | شاشات/نوافذ مصادقة | تسجيل دخول OpenSubtitles.com + اختيار لغات؛ رمز ربط `put.io/link` | `[CONFIRMED]` |
| 20 | **Trakt Auth & Sync** | `settings_trakt_*`, `api.trakt.tv/` | نافذة/شاشة مصادقة جهاز | رمز تفعيل جهاز + مزامنة Watchlist وWatch State | `[CONFIRMED]` |
| 21 | **Upsell / Paywall / Premium Status** | `upsell_*`, `purchase_*`, `premium_status_*`, `premium_badge.webp`, RevenueCat Paywalls | شاشة اشتراكات | خطط: Solo Monthly, Solo Annual, Solo Lifetime، تجربة مجانية، شارات خصم | `[CONFIRMED]` |
| 22 | **Passcode Screen / Dialog** | `passcode_*` | حوار قفل برمز | إنشاء/تأكيد/التحقق من رمز، عدّاد المحاولات | `[CONFIRMED]` |
| 23 | **Failure / Outdated Client / App Update** | **`FailureScreen button`**, `outdated_client_*`, `update_available_*`, `update_downloading_*`, `update_installing`, `update_verifying` | شاشات/حوارات نظام | عرض أخطاء، إشعار نسخة قديمة، تنزيل وتثبيت التحديثات | `[CONFIRMED]` |
| 24 | **Folder / Custom Section Picker** | `action_add_to_folder`, `folder_item_count`, `MediaCustomSection`, `LiveStreamSection.Custom` | حوار/شاشة مجلدات | إضافة عناصر إلى مجلدات مخصّصة | `[CONFIRMED]` |

## 2. حدود المعرفة البصرية للشاشات `[UNVERIFIED]`
لا يمكن إثبات التالي من الملفات الثابتة وحدها بسبب غياب الكود المصدري وتعتيم R8:
- الأبعاد الدقيقة للبطاقات (dp)، المسافات بين الصفوف/الأعمدة، ونصف قطر الزوايا (`CornerRadius`).
- الترتيب البصري الدقيق لجميع الأزرار داخل `MovieDetails` و`Settings` و`VideoPlayer`.
- الشكل الدقيق لكل ثيم (`Midnight`, `Forest`, `Lavender Dream`) وأي ثيمات إضافية محمّلة عن بُعد (`ThemeImageUrls` / `ThemeVideoUrls`).
