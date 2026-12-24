# تحليل الكود والمنطق الداخلي (Code & Logic Analysis) — Chillio 1.4.0

> **حدود التحليل `[BLOCKED / PARTIAL]`:** أدوات Decompilation المتقدمة (`jadx`, `apktool`, `dexdump`, `baksmali`, `java`) غير مثبّتة في بيئة العمل، وكود التطبيق محزّم ومعتّم بشدة بواسطة **R8/ProGuard** (9,057 كلاساً في `classes.dex` و1,107 كلاساً في `classes4.dex` بأسماء معتمة قصيرة). اعتمد هذا التحليل على قارئ DEX ثنائي مخصّص بلغة Python لفحص الرؤوس، الجداول، السلاسل النصية، استعلامات SQL، أوصاف Kotlinx Serialization، وثوابت البايت كود مباشرةً دون أي تخمين.

## 1. جرد ملفات DEX الأربعة `[CONFIRMED]`
| الملف | الحجم (بايت) | الإصدار | Checksum | سلاسل نصية | Types | Fields | Methods | Classes | المحتوى الرئيسي |
|---|---:|---|---|---:|---:|---:|---:|---:|---|
| `classes.dex` | 11,109,088 | `037` | `0x2ff0354a` | 52,521 | 14,501 | 42,512 | 65,525 | 11,973 | التطبيق الأساسي (معتّم: 9,057 كلاس)، RevenueCat (2,484)، ZXing (291)، Media3، Compose، Room، Lottie، Firebase |
| `classes2.dex` | 48,564 | `037` | `0x922792bf` | 798 | 251 | 186 | 398 | 38 | حماية Google Play PairIP (`com/pairip/licensecheck`: 35 + `application`: 1) + `ChillioApplication` |
| `classes3.dex` | 191,672 | `037` | `0xd97cae7f` | 1,059 | 240 | 427 | 1,359 | 133 | Java 8 Core Library Desugaring (`j$/time/*`) |
| `classes4.dex` | 962,888 | `037` | `0xe507df7f` | 6,563 | 2,470 | 3,961 | 7,858 | 1,135 | 1,107 كلاس معتّم + `org/apache/commons/net/ftp` (20) + **`is/xyz/mpv/MPVLib` (5)** + Ktor/OkHttp |

## 2. الكلاسات غير المعتّمة التابعة لـ `app.lumoslabs.chillio.*` `[CONFIRMED]`
1. `[classes2.dex]` `app.lumoslabs.chillio.ChillioApplication` (`extends android.app.Application`)
2. `[classes.dex]` `app.lumoslabs.chillio.MainActivity` (`extends Ltf1;`)
3. `[classes.dex]` `app.lumoslabs.chillio.core.di.TmdbDateAdapter`
4. `[classes.dex]` `app.lumoslabs.chillio.data.content.db.ChillioLocalMediaContentDatabase` + `_Impl`
5. `[classes.dex]` `app.lumoslabs.chillio.data.epg.db.ChillioIPTVEPGDatabase` + `_Impl`
6. `[classes.dex]` `app.lumoslabs.chillio.data.ipc.LauncherContentProvider`
7. `[classes.dex]` `app.lumoslabs.chillio.data.ipc.TopShelfProvider`

## 3. البنية المعمارية المستخرجة من أوصاف `kotlinx.serialization` `[CONFIRMED]`
رغم تعميم R8، احتفظت أوصاف `@Serializable` بأسماء الحزم والكلاسات الداخلية الأصلية مما كشف معمارية **Clean Architecture** واضحة:
- **`api.generated.models.*`** — نماذج OpenAPI مولّدة آلياً للتواصل مع خلفية Chillio (`AccountsResponse`, `AddAccountRequest`, `ClpAccount`, `IptvAccount`, `M3uAccount`, `PutioAccount`, `WebdavAccount`, `MasterAccount`, `DeviceToken`, `DirectAccessGrant`, `AccountLink`, `AvatarSection`, `AvatarImage`, `CLPFeed`, `MediaDiscoverySection`, `StorageSignedUrlRequest/Response`, `CreateFamilyJoinRequest201Response`, `UnlinkDevice200Response`).
- **`core.concurrency.*`** — `PersistedDiskAndMemoryCache.PayloadEntry`.
- **`core.di.*`** — `TmdbDateAdapter`.
- **`data.content.db.entity.*`** — كيانات Room للمحتوى (`ServerEntity`, `ServerContentEntity`, `LiveCategoryEntity`, `LiveStreamEntity`, `IPTVContentCategoryEntity`, `IPTVVideoEntity`, `IPTVSeriesEntity`, `IPTVSeriesEpisodeEntity`, `TMDBMovieEntity`, `TMDBTVShowEntity`, `TMDBTVShowSeasonEntity`, `TMDBTVShowEpisodeEntity`, `FileEntity`).
- **`data.epg.db.entity.*`** — كيانات Room لدليل البرامج (`EPGServerEntity`, `EPGSourceEntity`, `EPGChannelEntity`, `EPGChannelDisplayNameEntity`, `EPGProgramEntity`).
- **`data.clp.*`**, **`data.mdblist.*`**, **`data.opensubtitles.*`**, **`data.putio.*`**, **`data.tmdb.*`**, **`data.trakt.*`** — تكاملات خارجية منفصلة.
- **`domain.access.*`** (`DirectAccessGrant`), **`domain.cache.*`** (`CacheCleanupManager`, `CacheFileManager`), **`domain.client.*`** (`ChillioClientIDManager`), **`domain.content.cache.*`**, **`domain.content.localization.*`** (`TMDBLocalizationManager`), **`domain.featured.*`** (`FeaturedMovieManager`), **`domain.live.*`** (`GitHubTree`), **`domain.ratings.*`** (`MediaRatingsSnapshot`), **`domain.topshelf.*`** (`TopShelf`, `TopShelfRow`, `TopShelfTitle`).
- **`domain.models.preferences.*`** — تفضيلات الحساب والملف الشخصي (`TabBarLayoutPreference`, `TopShelfContentPreference`, `PlayerType`, `MediaDetailsStylePreference`, `AdultFilterPreference`, `LanguageFilterPreference`, `MediaSortOrderPreference`, `LiveOrderingPreference`, `AutoPlayCountdownPreference`, `AccountRefreshFrequencyPreference`, `UnrecognizedMediaFilterPreference`, `MovieSectionPreference.*`, `TVShowSectionPreference.*`, `LiveStreamSection.*`).
- **`domain.models.profile.*`** — `Profile`, `Profiles`, `Avatar`, `ChillioFavorites`, `ChillioWatchState` (`LiveStream`, `Movie`, `TVShow`).
- **`ui.features.addaccount.linkscan.*`** — `ScanToken`, `SignedEnvelope` (ربط الحساب عبر رمز QR).

## 4. قواعد البيانات المحلية (Room / SQLite) `[CONFIRMED]`
تم استخراج جمل `CREATE TABLE` الكاملة من `classes.dex`:

### أ. قاعدة البيانات الأولى: `chillio_media_content.db` (ومؤقتة `chillio_media_content_temp.db`)
1. `server` (`id`, `identifier` UNIQUE, `load_time`)
2. `server_content` (`server_id`, `media_type`, `load_time`, `server_total_used_space`)
3. `iptv_category` (`id`, `server_id`, `name`, `display_order`, `type`)
4. `iptv_content_category` (`server_id`, `content_id`, `category_id`, `content_type`, `display_order`)
5. `iptv_live_stream` (`stream_id`, `name`, `server_id`, `is_adult`, `is_4k`, `added`, `category_id`, `stream_icon`, `stream_playback_url`, `stream_epg_channel`, `display_order`, `server_and_stream_id`, `catchup_hours_availability`)
6. `iptv_video` (`id`, `server_id`, `name`, `category_id`, `stream_extension`, `tmdb_id`, `poster_url`, `addition_timestamp`)
7. `iptv_series` (`id`, `server_id`, `name`, `category_id`, `tmdb_id`, `poster_url`, `last_modified`, `air_year`)
8. `iptv_series_episode` (`id`, `server_id`, `series_id`, `season_number`, `episode_number`, `stream_extension`)
9. `movies` (`id`, `title`, `original_title`, `adult`, `popularity`, `overview`, `language`, `origin_country`, `release_date`, `vote_count`, `vote_average`, `poster_path`, `backdrop_path`, `genres_string`, `run_time`, `certification`, `collection_id`, `title_normalized`, `original_title_normalized`, `recognized`)
10. `tv_shows` (`id`, `title`, `adult`, `overview`, `language`, `first_air_date`, `vote_count`, `vote_average`, `poster_path`, `backdrop_path`, `imdb_id`, `origin_country`, `certification`, `type`, `tagline`, `popularity`, `original_title`, `title_normalized`, `recognized`)
11. `seasons` (`id`, `tv_show_id`, `overview`, `air_date`, `season_number`, `poster_path`, `recognized`)
12. `episodes` (`id`, `show_id`, `name`, `overview`, `air_date`, `episode_number`, `season_number`, `runtime`, `still_image_path`)
13. `file` (`file_id`, `name`, `server_id`, `path`, `content_type`, `size`, `created_at`, `updated_at`, `tmdb_movie_id`, `tmdb_episode_id`, `tmdb_show_id`, `parent_file_id`) — لملفات **WebDAV / FTP / Put.io**.

### ب. قاعدة البيانات الثانية: `chillio_epg_info.db`
1. `epg_server` (`id`, `identifier` UNIQUE)
2. `epg_source` (`id`, `server_id`, `source_url`, `load_date`)
3. `epg_channel` (`uid`, `id`, `source_id`)
4. `epg_channel_displayname` (`id`, `channel_uid`, `server_id`, `name`, `normalized_name`)
5. `epg_program` (`id`, `channel_uid`, `title`, `description`, `start_date`, `end_date`, `image_url`)

*(توجد أيضاً جداول Firebase Measurement/Transport القياسية مثل `google_app_measurement.db` ولا تخص منطق Chillio.)*

## 5. التخزين المحلي والإعدادات المشفّرة `[CONFIRMED]`
- **SharedPreferences / EncryptedSharedPreferences:** `chillio-prefs` (ذُكرت في `backup_rules.xml` و`data_extraction_rules.xml`) مع رسائل صريحة داخل DEX:
  - `Credentials retrieved from EncryptedSharedPreferences (atomic)`
  - `ClientID retrieved from EncryptedSharedPreferences (legacy)`
- **DataStore Preferences:** وجود `.preferences_pb` ومفاتيح إصدارات `datastore-preferences: 1.1.7`.
- **أبرز المفاتيح المؤكدة في الكود:** `auto_select_profile_last_id`, `auto_select_profile_pinned_id`, `auto_select_profile_recent_ids`, `home_last_selected_tab`, `general_onboarding_completed`, `beta_onboarding_completed`, `live_categories_sort`, `live_channels_sort`, `live_player_order`, `epg_auto_load_on_startup`, `auto_play_next_episode`, `auto_play_countdown`, `external_player_package`.

## 6. محركات تشغيل الفيديو `[CONFIRMED]`
1. **Media3 / ExoPlayer** — يدعم `HlsMediaSource`, `DashMediaSource`, `RtspMediaSource`, `SsMediaSource`, `RtmpDataSource`, ومسارات ترجمة (`Subrip`, `Ssa`, `Ttml`, `Tx3g`, `Vobsub`, `Webvtt`, `Dvb`). يوجد منطق `FallbackToNextPlayer` و`RetryActivePlayer`.
2. **libmpv (`is.xyz.mpv.MPVLib`)** — موجود في `classes4.dex` (5 كلاسات: `MPVLib`, `EventObserver`, `LogObserver`, `MpvEvent`, `MpvFormat`). **ملاحظة حاسمة:** المكتبة الأصلية `libmpv.so` **غير موجودة** في الحزمة الحالية لأن `config.armeabi_v7a.apk` مفقود!
3. **مشغلات خارجية عبر Intents** — VLC, MX Player, MX Player Pro, Just Player, mpv-android (`ExternalPlaybackScreen`).

## 7. الاتصال بالإنترنت ونقاط النهاية الخارجية (URLs) `[CONFIRMED]`
- **خلفية Chillio:** `https://api.chillio.app`, `https://beta.api.chillio.app`, `https://account.chillio.app`, `https://account.chillio.app/link?code=`, `https://account.chillio.app/premium`, `https://chillio.app` (`/feedback`, `/legal`).
- **مسارات REST API مؤكدة:** `v1/accounts`, `v1/accounts/clp`, `v1/accounts/iptv`, `v1/accounts/m3u`, `v1/accounts/putio`, `v1/accounts/webdav`, `v1/accounts/{type}/{id}`, `v1/auth/device-token`, `v1/avatars`, `v1/devices`, `v1/devices/link-requests/{code}`, `v1/devices/unlink`, `v1/family/join-requests/{requestId}`, `v1/media/discovery`, `v1/storage/signed-urls`.
- **خدمات الطرف الثالث:**
  - **TMDB:** `https://api.themoviedb.org/3/` وصور `https://image.tmdb.org/t/p/` (`w185`, `w780`, `original`)
  - **Trakt:** `https://api.trakt.tv/` (`users/settings`, device code auth, token refresh)
  - **OpenSubtitles:** `https://api.opensubtitles.com/api/v1/`
  - **Put.io:** `https://api.put.io/v2/` و`https://put.io/link?code=`
  - **MDBList:** `https://api.mdblist.com/`
  - **GitHub Updates:** `https://api.github.com/repos/` و`https://raw.githubusercontent.com/`
  - **Supabase Avatars:** `https://gfwfxbvnzdnsevuharmg.supabase.co/storage/v1/object/public/avatar_images/v2/placeholder.png`
  - **YouTube Trailers:** `https://www.youtube.com/watch?v=` و`https://i.ytimg.com/vi/`
  - **RevenueCat / Firebase / Discord:** `api.revenuecat.com`, `discord.gg/meWMbCk7Jn`, Firebase Crashlytics / AppCheck / Analytics / Installations.
- **ملاحظة أمنية:** تم العثور على مفاتيح إعداد Firebase القياسية داخل `resources.arsc` (`google_api_key`, `google_app_id`, `gcm_defaultSenderId`, `google_storage_bucket`, `project_id`, `crashlytics.mapping_file_id`) **وتم حجب قيمها بالكامل** دون نشرها التزاماً بقواعد الأمان.
