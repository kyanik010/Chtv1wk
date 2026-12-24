# تحليل بنية Android (Android Architecture) — Chillio 1.4.0

> جميع المعلومات مستخرجة مباشرة عبر فك ترميز `AndroidManifest.xml` و`config.xhdpi/AndroidManifest.xml` و`res/xml/*.xml` و`resources.arsc` بصيغتها الثنائية الأصلية (AXML / ARSC).

## 1. البيانات الأساسية للحزمة `[CONFIRMED]`
- **المصدر:** `AndroidManifest.xml` (سطر 1-2) + `manifest.json`
- **Package Name:** `app.lumoslabs.chillio`
- **App Name (`android:label`):** `@string/app_name` = `Chillio` (`0x7f1100a2`)
- **Version Name:** `1.4.0`
- **Version Code:** `180`
- **Min SDK:** `24` (Android 7.0)
- **Target SDK / Compile SDK:** `36` (Android 16)
- **Required Split Types:** `base__abi,base__density` (`com.android.vending.splits.required=true`)
- **Derived APK ID:** `2` (`STAMP_TYPE_DISTRIBUTION_APK` من `https://play.google.com/store`)
- **إصدار Android Gradle Plugin:** `9.2.1` (`META-INF/com/android/build/gradle/app-metadata.properties`)

## 2. هوية النظام والمنصة (Android TV / Leanback) `[CONFIRMED]`
- `<uses-feature android:name="android.hardware.touchscreen" android:required="false" />`
- `<uses-feature android:name="android.software.leanback" android:required="true" />`
- فئة الإطلاق هي `android.intent.category.LEANBACK_LAUNCHER` فقط (لا توجد `LAUNCHER` عادية للهواتف).
- **الاستنتاج `[CONFIRMED]`:** التطبيق موجّه أساساً لمنصات **Android TV / Google TV** مع التحكم بجهاز الريموت (D-Pad).

## 3. إعدادات `<application>` `[CONFIRMED]`
- `android:name`: `com.pairip.application.Application` (غلاف حماية Google Play PairIP قبل تشغيل `app.lumoslabs.chillio.ChillioApplication` الموجود في `classes2.dex`).
- `android:theme`: `@0x7f120134` → `@style/Theme.Chillio` (الأب: `Theme.AppCompat.DayNight.NoActionBar`، خلفية النافذة والخلفية الأساسية = `@android:color/black` `#FF000000`).
- `android:icon`: `@mipmap/ic_launcher` (`0x7f0e0001`).
- `android:banner`: `@mipmap/app_banner` (`0x7f0e0000`).
- `android:allowBackup`: `true`، مع `fullBackupContent="@xml/backup_rules"` و`dataExtractionRules="@xml/data_extraction_rules"`.
  - كلا الملفين (`res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`) يضمان `<include domain="sharedpref" path="chillio-prefs.xml" requireFlags="clientSideEncryption" />`.
- `android:supportsRtl`: `true`.
- `android:usesCleartextTraffic`: `true` (ضروري لروابط IPTV عبر HTTP غير المشفّر).
- `android:extractNativeLibs`: `false`.
- `android:appComponentFactory`: `androidx.core.app.CoreComponentFactory`.

## 4. الأذونات المطلوبة (`<uses-permission>`) `[CONFIRMED]`
1. `android.permission.INTERNET`
2. `android.permission.ACCESS_NETWORK_STATE`
3. `android.permission.WAKE_LOCK`
4. `com.android.vending.BILLING`
5. `com.android.vending.CHECK_LICENSE` (مرتبط بـ PairIP `LicenseActivity`)
6. `com.android.providers.tv.permission.READ_EPG_DATA`
7. `com.android.providers.tv.permission.WRITE_EPG_DATA`
8. `com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE`
9. `android.permission.ACCESS_ADSERVICES_ATTRIBUTION`
10. `android.permission.ACCESS_ADSERVICES_AD_ID`
11. `app.lumoslabs.chillio.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`protectionLevel=0x2` / `signature`)

## 5. استعلامات الحزم الخارجية (`<queries>`) `[CONFIRMED]`
- مشغلات فيديو خارجية:
  - `org.videolan.vlc` (VLC)
  - `com.mxtech.videoplayer.ad` (MX Player)
  - `com.mxtech.videoplayer.pro` (MX Player Pro)
  - `com.brouken.player` (Just Player)
  - `is.xyz.mpv` (mpv-android)
- تطبيق شقيق/مكمّل:
  - `app.lumoslabs.chillhub`
  - `app.lumoslabs.chillhub.debug`
- خدمات الفوترة:
  - `com.android.vending.billing.InAppBillingService.BIND`
  - `com.google.android.apps.play.billingtestcompanion.BillingOverrideService.BIND`

## 6. جميع المكونات (Activities / Providers / Services / Receivers) `[CONFIRMED]`

### أ. Activities (8 أنشطة)
| الاسم | exported | launchMode / Theme | الدور |
|---|---|---|---|
| `app.lumoslabs.chillio.MainActivity` | `true` | `singleTask` (`launchMode=2`) | **نقطة الدخول الرئيسية والوحيدة للتطبيق** (Single-Activity Compose Architecture) |
| `com.revenuecat.purchases.amazon.purchasing.ProxyAmazonBillingActivity` | (افتراضي) | `@0x01030010` | وسيط فوترة أمازون (RevenueCat) |
| `com.revenuecat.purchases.SimulatedStoreErrorDialogActivity` | (افتراضي) | `@0x01030226` | حوار أخطاء متجر RevenueCat التجريبي |
| `com.android.billingclient.api.ProxyBillingActivity` | `false` | `@0x01030010` | وسيط Google Play Billing |
| `com.android.billingclient.api.ProxyBillingActivityV2` | `false` | `@0x01030010` | وسيط Google Play Billing v2 |
| `com.google.android.gms.common.api.GoogleApiActivity` | `false` | `@0x01030010` | واجهة Google Play Services |
| `androidx.compose.ui.tooling.PreviewActivity` | **`true`** | — | أداة معاينة Compose (تسرّبت لنسخة الإنتاج؛ يُنصح بعدم تصديرها في إعادة البناء) |
| `com.google.android.play.core.common.PlayCoreDialogWrapperActivity` | `false` | `Theme.PlayCore.Transparent` | حوار Play Core |
| `com.pairip.licensecheck.LicenseActivity` | `false` | — | فحص ترخيص Google Play PairIP |

### ب. Deep Links `[CONFIRMED]`
- على `MainActivity`: `ACTION_VIEW` + `DEFAULT` + `BROWSABLE` للمسار:
  - `chillio://play`

### ج. Content Providers (4 مزوّدات)
1. **`app.lumoslabs.chillio.data.ipc.LauncherContentProvider`** (`exported=true`, authority: `app.lumoslabs.chillio.launcher`) — مشاركة البيانات مع المشغّل/ChillHub.
2. **`app.lumoslabs.chillio.data.ipc.TopShelfProvider`** (`exported=true`, process: `:topshelf`, authority: `app.lumoslabs.chillio.topshelf`, intent: `app.lumoslabs.chillhub.action.TOP_SHELF`, version: `1`).
3. `androidx.startup.InitializationProvider` (`exported=false`) — يهيئ Emoji2, Lifecycle, ProfileInstaller, OkHttp PlatformInitializer.
4. `com.google.firebase.provider.FirebaseInitProvider` (`exported=false`, `initOrder=100`).

### د. Services (7 خدمات)
1. `com.google.firebase.components.ComponentDiscoveryService` (يسجل 11 مسجلاً: AppCheck PlayIntegrity, Analytics, Crashlytics, Sessions, Installations, CommonKtx, DataTransport)
2. `com.google.android.gms.measurement.AppMeasurementService`
3. `com.google.android.gms.measurement.AppMeasurementJobService` (`BIND_JOB_SERVICE`)
4. `androidx.room.MultiInstanceInvalidationService` (`directBootAware=true`)
5. `com.google.firebase.sessions.SessionLifecycleService` (`enabled=false`)
6. `com.google.android.datatransport.runtime.backends.TransportBackendDiscovery` (CCT)
7. `com.google.android.datatransport.runtime.scheduling.jobscheduling.JobInfoSchedulerService`

### هـ. Broadcast Receivers (3 مستقبلات)
1. `com.google.android.gms.measurement.AppMeasurementReceiver`
2. `androidx.profileinstaller.ProfileInstallReceiver` (`exported=true`, `DUMP`)
3. `com.google.android.datatransport.runtime.scheduling.jobscheduling.AlarmManagerSchedulerBroadcastReceiver`

## 7. تحليل إعدادات التوقيع `[CONFIRMED]`
- لا توجد ملفات توقيع v1 (`*.MF`, `*.SF`, `*.RSA`) داخل `META-INF/` لأن APK موقّع بنظام v2/v3 المدمج في الكتلة الثنائية غير المحفوظة عند فك الضغط.
- وجود `stamp-cert-sha256` يدل على ختم توزيع Google Play.

## 8. تباين حزم Splits بين `manifest.json` و`res/xml/splits0.xml` `[CONFIRMED]`
- **`manifest.json` (13 ملفاً في XAPK الأصلي، الحجم الكلي `41,639,906` بايت):** `base` + `config.armeabi_v7a` + `config.xhdpi` + 10 لغات (`de, es, zh, ru, tr, fr, it, ja, ko, pt`).
- **`res/xml/splits0.xml` (16 لغة معرّفة):** يذكر 6 لغات إضافية غير موجودة في `manifest.json`: `el, iw, nb, nl, pl, sv`.
- **اللغة العربية (`ar`):** **غير مدرجة** لا في `manifest.json` ولا في `splits0.xml`.
