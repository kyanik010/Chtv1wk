# تحليل المكتبات والاعتماديات (Dependencies & SDKs) — Chillio 1.4.0

> جميع الإصدارات أدناه مؤكدة مباشرة من ملفات `META-INF/*.version` وملفات `*.properties` في الجذر، مع التحقق من وجودها داخل `classes.dex`–`classes4.dex`.

## 1. واجهة المستخدم (Jetpack Compose & AndroidX TV) `[CONFIRMED]`
| المكتبة | الإصدار المؤكد | المصدر | دليل وجودها/استخدامها |
|---|---|---|---|
| `androidx.compose.*` (ui, foundation, animation, runtime) | `1.10.3` | `META-INF/*.version` | أساسية — التطبيق مبني بالكامل بـ Compose (`EnterExitTransition`, `FocusRequester`, إلخ) |
| `androidx.compose.material3` | `1.4.0` | `META-INF/*.version` | أساسية — أنظمة Material 3 |
| `androidx.compose.material` | `1.10.3` | `META-INF/*.version` | مساعدة (ripple / icons-core `1.7.8`) |
| `androidx.tv:tv-foundation` | `1.0.0` | `META-INF/*.version` | أساسية لـ Android TV |
| `androidx.tv:tv-material` | `1.1.0` | `META-INF/*.version` | أساسية لـ Android TV |
| `androidx.constraintlayout:constraintlayout-compose` | `1.1.1` | `META-INF/*.version` | موجودة (الاستخدام الفعلي `[UNVERIFIED]` بسبب R8) |
| `androidx.navigation:navigation-compose` | `2.9.8` | `META-INF/*.version` | أساسية — وجود `NavController` / `startDestination` في DEX |
| `androidx.activity:activity-compose` | `1.12.4` | `META-INF/*.version` | أساسية |
| `androidx.lifecycle:*` (runtime/viewmodel compose) | `2.10.0` | `META-INF/*.version` | أساسية |
| `androidx.palette:palette-ktx` | `1.0.0` | `META-INF/*.version` | مساعدة — استخراج ألوان من البوسترات (الاستخدام الدقيق `[UNVERIFIED]`) |
| `androidx.tvprovider:tvprovider` | `1.0.0` | `META-INF/*.version` | مساعدة — تكامل قنوات Android TV / TopShelf |
| `androidx.compose.ui:ui-tooling*` | `1.10.3` | `META-INF/*.version` + Manifest | أداة تطوير تسرّبت لنسخة الإنتاج (`PreviewActivity` exported!) |

## 2. التخزين المحلي وقواعد البيانات `[CONFIRMED]`
| المكتبة | الإصدار المؤكد | الاستخدام المؤكد |
|---|---|---|
| `androidx.room:room-runtime` / `room-ktx` | `2.8.4` | **مستخدمة فعلياً** — قاعدتا `chillio_media_content.db` و`chillio_epg_info.db` |
| `androidx.sqlite:sqlite-framework` | `2.6.2` | محرك Room الأساسي |
| `androidx.datastore:datastore-preferences` | `1.1.7` | **مستخدمة فعلياً** — `.preferences_pb` |
| `androidx.security:security-crypto` | `1.1.0` | **مستخدمة فعلياً** — `EncryptedSharedPreferences` لتخزين `ClientID` وبيانات الاعتماد |

## 3. الشبكة والتسلسل والوسائط `[CONFIRMED]`
| المكتبة | الإصدار / الدليل | ملاحظات مهمة |
|---|---|---|
| **Ktor Client** (`io.ktor`) | `META-INF/native-image/io.ktor` + DEX (`OkHttpEngineContainer`) | محرك الشبكة الأساسي مع OkHttp Engine |
| **OkHttp** (`okhttp3`) | `META-INF/native-image/okhttp` + `InitializationProvider` | طبقة HTTP الأساسية |
| **Retrofit** | سلاسل أخطاء في DEX (`Multiple Retrofit annotations found`) | `[STRONGLY SUPPORTED]` مستخدمة أو مدمجة لبعض واجهات REST (مثل API المولّدة/المتكاملة) |
| **kotlinx.serialization** | `META-INF/org/jetbrains/kotlinx` + عشرات الأوصاف في DEX | **مستخدمة فعلياً** لتسلسل JSON لجميع النماذج |
| **Moshi** | `app.lumoslabs.chillio.core.di.TmdbDateAdapter` | **موجودة جزئياً** (محوّل تاريخ TMDB) |
| **Apache Commons Net** | `org/apache/commons/net/ftp` (20 كلاساً في `classes4.dex`) | **مستخدمة فعلياً** لبروتوكول FTP |
| **Coil 2 & Coil 3** | `Lcoil/ImageLoader;` + `Lcoil3/network/ConnectivityChecker;` | **تكرار/ازدواجية مكتبات:** RevenueCat يعتمد على `CoilImageDownloader` بينما التطبيق يشير إلى Coil 3 |
| **Media3 / ExoPlayer** | `androidx.media3.*` (HLS, DASH, RTSP, RTMP, SmoothStreaming) | **مستخدمة فعلياً** كمشغل أساسي |
| **libmpv (`is.xyz.mpv`)** | 5 كلاسات في `classes4.dex` | **مستخدمة برمجياً كمشغل ثانٍ**؛ لكن **`libmpv.so` مفقود** بسبب نقص `config.armeabi_v7a.apk`! |
| **Lottie Compose** | `LottieAnimationSizeElement` + `res/raw/loading_animation*.json` | **مستخدمة فعلياً** لحركات التحميل |
| **ZXing** | `com.google.zxing` (291 كلاساً في `classes.dex`) | **مستخدمة فعلياً** لتوليد/معالجة رموز QR للربط |
| **Kotlinx Coroutines** | `1.11.0` (`META-INF/*.version`) | أساسية للعمليات غير المتزامنة |
| **Java 8 Time Desugaring** | `classes3.dex` (`j$/time/*`, 133 كلاساً) | دعم `java.time` على Android 7.0+ (`minSdk 24`) |

## 4. الفوترة والخدمات الخارجية والحماية `[CONFIRMED]`
| المكتبة / الخدمة | الإصدار المؤكد | المصدر |
|---|---|---|
| **RevenueCat Purchases** | (2,484 كلاساً في `classes.dex`) | اشتراكات وPaywalls وAmazon Billing |
| **Google Play Billing** | `8.3.0` | `billing.properties` + Manifest |
| **Google Play Integrity / PairIP** | `1.6.0` + `classes2.dex` (36 كلاساً) | `integrity.properties` + `com.pairip.*` |
| **Google Play App Update** | `2.1.0` | `app-update.properties` / `app-update-ktx.properties` |
| **Firebase Analytics** | `23.2.0` | `firebase-analytics.properties` |
| **Firebase Crashlytics / AppCheck / Sessions / Installations** | مسجّلة في `ComponentDiscoveryService` | `AndroidManifest.xml` + `classes.dex` |
| **Google Play Services (Base/Basement/Tasks/Location/Measurement/Auth Blockstore)** | `18.9.0` / `18.4.0` / `19.0.0` / `23.2.0` / `16.4.0` | ملفات `play-services-*.properties` |

## 5. مكتبات تم التحقق من **عدم** وجودها `[CONFIRMED]`
- **Glide:** غير موجودة (`0` مراجع).
- **Hilt / Dagger:** غير موجودة (`0` مراجع).
- **Koin:** غير موجودة (`0` مراجع).
- **Sentry / Bugsnag:** غير موجودة (`0` مراجع).
- **Legacy ExoPlayer2:** غير موجودة (المستخدم هو `Media3` الحديث).
- **LibVLC المدمج:** غير موجود (التطبيق فقط يستعلم عن تطبيق VLC الخارجي `org.videolan.vlc` عبر `<queries>`).

## 6. تنبيه أمني (دون كشف أي قيمة سرية) `[CONFIRMED]`
- توجد قيم إعداد Firebase القياسية داخل `resources.arsc` (`google_api_key`, `google_app_id`, `gcm_defaultSenderId`, `google_storage_bucket`, `project_id`, `com.google.firebase.crashlytics.mapping_file_id`). تم حجب جميع القيم وعدم نسخها في أي تقرير.
- **ملاحظة لإعادة البناء:** يجب استخدام مشروع Firebase وRevenueCat مستقلين بالكامل، وعدم إعادة استخدام أي معرّف أو مفتاح من الحزمة الأصلية.
