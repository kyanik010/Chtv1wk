# خريطة التنقل (Navigation Flow) — Chillio 1.4.0

> جميع المسارات التالية مبنية على `AndroidManifest.xml` (Activity/Deep Link)، ونصوص `classes.dex` (سجلات التنقل والتركيز `NavController`، `DrawerSplitView`، `BackHandler`)، وموارد `strings`. **ملاحظة:** مسارات Compose الداخلية الدقيقة (`String` routes / `@Serializable` route classes) معتّمة داخل R8، لذا تم رسم العلاقات الوظيفية المؤكدة فقط.

## 1. نقطة الدخول والتفرّع الأولي `[CONFIRMED]`
- **نقطة الإطلاق:** `app.lumoslabs.chillio.MainActivity` (`LEANBACK_LAUNCHER`, `singleTask`).
- **رابط الدخول المباشر (Deep Link):** `chillio://play` يفتح `MainActivity` مباشرةً لتشغيل محتوى محدد.
- **موفّرو التكامل الخارجي (ChillHub IPC):** `LauncherContentProvider` (`app.lumoslabs.chillio.launcher`) و`TopShelfProvider` (`app.lumoslabs.chillio.topshelf`).

## 2. المخطط الهيكلي للتنقل `[STRONGLY SUPPORTED]`

```mermaid
flowchart TD
    Launch["MainActivity (LEANBACK_LAUNCHER)"] --> Onboarding{"Onboarding Completed?\ngeneral_onboarding_completed"}
    Onboarding -- "لا" --> GenOnb["General / Beta Onboarding\n(QR + شروط + Premium)"]
    GenOnb --> HasAcct{"يوجد حساب مضاف؟"}
    Onboarding -- "نعم" --> HasAcct
    HasAcct -- "لا" --> Welcome["Welcome Setup\n(Add Account)"]
    Welcome --> AddAcct["Add Account\n(Xtream / M3U / FTP / WebDAV / Put.io / ChillLink)"]
    AddAcct --> LinkQR["Link by Phone / QR\n(account.chillio.app/link)"]
    AddAcct --> PutIOAuth["Put.io Device Auth\n(put.io/link)"]
    AddAcct --> HomeCheck
    HasAcct -- "نعم" --> HomeCheck{"تعدد الملفات الشخصية؟\nauto_select_profile_*"}
    HomeCheck -- "نعم / غير مثبت" --> WhoWatch["Who's Watching?\n(Switch Profiles)"]
    WhoWatch --> Passcode{"محمي برمز؟"}
    Passcode -- "نعم" --> PinDlg["Passcode Dialog"]
    PinDlg --> Home
    Passcode -- "لا" --> Home
    WhoWatch --> Avatars["GridAvatarsScreen"]
    HomeCheck -- "ملف تلقائي" --> Home["HomeScreen\n(شريط تبويب علوي + DrawerSplitView)"]

    Home --> TabLive["تبويب Live\n(LiveScreen)"]
    Home --> TabMovies["تبويب Movies"]
    Home --> TabShows["تبويب Shows"]
    Home --> TabGuide["تبويب TV Guide\n(TVGuide)"]
    Home --> Search["Search Screen"]
    Home --> Settings["Settings"]

    TabLive --> Player["Video Player\n(Media3 / libmpv)"]
    TabLive --> MultiView["Multi-View"]
    TabGuide --> Player
    TabMovies --> Details["Movie / TV Show Details"]
    TabShows --> Details
    Home --> Continue["ContinueWatchingScreen"]
    Continue --> Player
    Details --> Player
    Details --> ExtPlayer["ExternalPlaybackScreen\n(VLC / MX / Just / mpv)"]

    Player --> GuideDrawer["LivePlayerGuideDrawer\n(أقسام + قنوات)"]
    Player --> Subtitles["OpenSubtitles / Audio / Tracks"]
    Player --> MultiView

    Settings --> AcctMgmt["Account Settings & EPG Sources"]
    Settings --> PlayerPref["Player Preferences\n(75 خياراً)"]
    Settings --> Trakt["Trakt Device Auth"]
    Settings --> OpenSub["OpenSubtitles Setup"]
    Settings --> ThemeSet["Theme & Tab Layout & Top Shelf"]
    Settings --> Upsell["Upsell / Paywall\n(RevenueCat)"]
    Settings --> WhoWatch

    Launch -. "Deep Link: chillio://play" .-> Player
```

## 3. تفاصيل سلوك التنقل والتركيز (D-Pad / BackHandler) `[CONFIRMED]`
- **`HomeScreen`:** يحتوي على شريط تبويب علوي (`HomeScreen back to top bar`, `HomeScreen initial tabs`) قابل لإعادة الترتيب والإخفاء (`settings_tab_layout`).
- **`DrawerSplitView`:** قائمة جانبية قابلة للطي تدعم الدخول البرمجي (`DrawerSplitView programmatic open`) واستعادة التركيز بعد التنقل (`DrawerSplitView restore after navigation`).
- **`LiveScreen`:** ينتقل بالتركيز إلى الدرج الجانبي (`LiveScreen navigate to drawer`) ويعيد التركيز عند الرجوع (`LiveScreen restore focus`).
- **`TVGuide`:** يعالج زر الرجوع (`TVGuide BackHandler program→thumbnail`) للعودة من قائمة البرامج إلى صورة المعاينة المصغّرة ثم إلى الأعلى.
- **`LivePlayerGuideDrawer`:** درج علوي/جانبي فوق المشغل يعرض الأقسام ثم القنوات (`initial sections focus` → `channels focus`).
- **`ContinueWatching` / `ExternalPlayback` / `Player`:** يمكن فتح المشغل من أكثر من مسار (Live، TV Guide، Movies/Shows Details، Continue Watching، Deep Link `chillio://play`).
- **`FailureScreen` / `OutdatedClient` / `UpdateAvailable`:** شاشات وحوارات اعتراضية عند حدوث خطأ أو توفر تحديث.

## 4. القيود `[UNVERIFIED]`
- الانتقالات البصرية الدقيقة (Slide / Scale / Fade duration) ومسارات NavGraph الداخلية المرمّزة لا يمكن استخراجها بدقة كاملة دون فك تشويش R8 أو تشغيل التطبيق.
