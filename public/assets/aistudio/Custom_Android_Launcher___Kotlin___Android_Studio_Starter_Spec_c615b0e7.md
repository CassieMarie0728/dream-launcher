# **Custom Android Launcher — Kotlin & Android Studio Starter Spec**

**Project Codename:** Blackout Home (working title — rename whenever)  
**Owner:** Cass (private sideloaded APK — zero Play Store overhead)  
Target Hardware: Samsung Galaxy S24 FE (Android)  
Dev Environment: HP Laptop (`15-fd0xxx`, Windows 11\) \+ Android Studio  
**Design Inspiration:** Action Launcher (speed & quick menus) \+ One4Home (deep styling & library feel) \+ Hyperion (clean theming & tight grid control)  
Source Requirements: Cass's Dec 17, 2026 overnight self-note

# **1\. Executive Summary**

Commercial Android launchers keep making you pick your poison: great customization locked behind a subscription, a slick drawer that refuses to evict apps you already sorted into folders, or free-form grids where one fat-fingered nudge turns your home screen into a crime scene of overlapping labels. Because this is a private APK built strictly for your S24 FE, we skip the Play Store bureaucracy, skip the paywalls, and engineer straight for the actual problem: managing 1,000+ installed apps and web apps/PWAs without losing your mind.

The \#1 architectural decision is treating **drawer-to-folder eviction as a first-class database rule**, not an afterthought. The moment an app is dropped into a custom folder, its database flag flips (isEvictedFromMainDrawer \= true) and it disappears from the main Unsorted view. No more endlessly scrolling past 1,000+ icons to hunt down the three stragglers you installed last week.

## **MVP vs. Phase 2 Breakdown**

Ship something fast enough to live on your S24 FE after one weekend, then layer in the heavy visual polish without breaking core usability.

| Area | MVP (Weekend 1 — Daily Driver) | Phase 2 (Polish & Chaos Tuning) |
| :---- | :---- | :---- |
| **App Loading** | Load 1,000+ apps & PWAs via `LauncherApps` \+ Room sync; incremental install/uninstall updates | Search synonyms, usage-frequency sort, hidden-app vault, Dual Messenger/Work profile badges |
| **Drawer & Eviction** | Custom folders \+ **Unsorted Only** / **All Apps** toggle \+ multi-select bulk move \+ one-tap restore to Unsorted | Nested sub-folders, smart auto-categorization rules, custom tab order & swipeable category bar |
| **Home Screen** | Multi-page `HorizontalPager` (add, reorder, delete pages) \+ strict `cols × rows` grid \+ padding sliders | Dock customization, swipe up/down gestures per icon, backup/restore JSON layout export |
| **Widgets** | Clock widget slot at top of Page 0 \+ native `AppWidgetHost` picker & resizing | Stackable widgets, custom widget corner radius/padding, distressed frame overlays |
| **Customization** | **Void Black / Blood Oath** default theme \+ 2 swappable presets \+ per-folder color/label/grid basics | Per-app icon packs, custom PNG overlays/covers, badge styles, blur shaders, texture overlays |
| **Quick Controls** | Long-press home popup menu (Home / Folders / Theme / Settings) | 4 selectable Settings UI layout presets (Minimal, Card Stack, Sidebar, Raw Terminal) |

# **2\. Recommended Tech Stack**

Every library below is free, actively maintained, Kotlin-first, and built to stay responsive with 1,000+ items on an S24 FE.

| Layer | Choice | Why It Earns Its Spot |
| :---- | :---- | :---- |
| **Language** | Kotlin 2.0+ | Standard Android toolchain, null safety, coroutines out of the box |
| **UI Framework** | Jetpack Compose \+ Material 3 | Fast custom theming, smooth `HorizontalPager`, clean `LazyVerticalGrid` virtualization |
| **Local Database** | Room (SQLite) | Reactive `Flow` queries make drawer eviction instant, atomic, and dead reliable |
| **Preferences** | Jetpack DataStore (Preferences) | Async, corruption-safe storage for active theme preset, grid dimensions, and toggles |
| **App & Shortcut Discovery** | `LauncherApps` API \+ `PackageManager` | Official Android way to enumerate activities, PWAs, pinned shortcuts, and profile handles |
| **Widgets** | `AppWidgetHost` \+ `AppWidgetManager` | Native Android widget hosting with lifecycle-safe binding and resizing |
| **Icon Caching** | In-memory `LruCache` \+ disk PNG cache | Prevents decoding 1,000+ adaptive drawables on every scroll or cold start |
| **Async / Concurrency** | Kotlin Coroutines \+ `StateFlow` | Keeps package scanning and icon rasterization strictly off the UI thread |
| **DI (Pragmatic)** | Simple `AppContainer` class (or Hilt later) | Zero annotation-processor overhead for a solo personal build |
| **Serialization** | `kotlinx.serialization` | Clean JSON import/export for backing up your layout & folders |

# **3\. Core Data Model (Room \+ DataStore)**

Keep app state, folders, and home-screen placement **normalized in Room** so sorting, eviction, and page reordering never fight each other. Global visual defaults live in **DataStore**.

## **Eviction Logic (The Rule That Fixes Your \#1 Pain Point)**

* Each installed app has a single row in `apps` keyed by `componentKey` (`"$packageName/$activityName/$userSerial"`).  
* **Single-folder MVP rule:** `folderId: String?` points to its assigned folder, and `isEvictedFromMainDrawer: Boolean` flips to `true` when assigned.  
* **Unsorted Only query:** `WHERE isEvictedFromMainDrawer = 0 AND isHidden = 0 ORDER BY labelLower ASC`  
* **All Apps query:** `WHERE isHidden = 0 ORDER BY labelLower ASC`  
* **Remove / Re-home:** Moving an app back to Unsorted simply sets `folderId = null, isEvictedFromMainDrawer = false`. Uninstalling an app cleans up its row automatically via `LauncherApps.Callback`.  
* *Future note:* If you later want one app inside multiple folders simultaneously, add an `AppFolderCrossRef` join table without touching `HomeItemEntity` or `isEvictedFromMainDrawer`.

## **Room Entities & Starter Kotlin Models**

```
package com.cass.launcher.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "apps")
data class AppEntry(
    @PrimaryKey val componentKey: String, // "pkg/activity/userSerial"
    val packageName: String,
    val activityName: String,
    val userSerial: Long = 0L,
    val label: String,
    val labelLower: String, // pre-lowercased for instant search
    val isPwaOrShortcut: Boolean = false,
    val shortcutId: String? = null,
    val customLabel: String? = null,
    val customIconUri: String? = null,
    val folderId: String? = null,
    val isEvictedFromMainDrawer: Boolean = false, // true once placed in a folder
    val isHidden: Boolean = false,
    val lastInstalledAt: Long = 0L
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val folderId: String, // UUID
    val name: String,
    val sortOrder: Int = 0,
    val shapeStyle: String = "CUT_CORNER", // CIRCLE, SQUIRCLE, CUT_CORNER, HEX
    val coverIconUri: String? = null,
    val badgeStyle: String = "DOT", // NONE, DOT, COUNT
    val accentColorHex: String = "#981518",
    val backgroundColorHex: String = "#0B0F0F",
    val bgOpacity: Float = 0.88f,
    val blurEnabled: Boolean = true,
    val innerColumns: Int = 4,
    val showLabelsInside: Boolean = true
)

@Entity(tableName = "home_pages")
data class HomePageEntity(
    @PrimaryKey val pageId: String, // UUID
    val pageOrder: Int, // 0 = main page with top clock widget slot
    val isDefaultLanding: Boolean = false,
    val label: String? = null
)

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey val itemId: String, // UUID
    val pageId: String,
    val itemType: String, // "APP", "FOLDER", "SHORTCUT", "WIDGET"
    val refId: String, // componentKey, folderId, or appWidgetId string
    val gridRow: Int, // strict row index (0-based)
    val gridCol: Int, // strict col index (0-based)
    val rowSpan: Int = 1,
    val colSpan: Int = 1,
    val customLabel: String? = null,
    val overrideBadgeStyle: String? = null
)
```

## **Eviction Queries in `AppDao`**

```
package com.cass.launcher.core.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Default drawer view: sorted apps vanish from here immediately
    @Query("SELECT * FROM apps WHERE isEvictedFromMainDrawer = 0 AND isHidden = 0 ORDER BY labelLower ASC")
    fun observeUnsortedApps(): Flow<List<AppEntry>>

    // Toggleable full list for sanity checks or finding anything fast
    @Query("SELECT * FROM apps WHERE isHidden = 0 ORDER BY labelLower ASC")
    fun observeAllApps(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps WHERE folderId = :folderId AND isHidden = 0 ORDER BY labelLower ASC")
    fun observeAppsInFolder(folderId: String): Flow<List<AppEntry>>

    // Bulk move + instant eviction in one SQL statement
    @Query("UPDATE apps SET folderId = :folderId, isEvictedFromMainDrawer = 1 WHERE componentKey IN (:keys)")
    suspend fun moveAppsToFolderAndEvict(keys: List<String>, folderId: String)

    // One-tap return to Unsorted
    @Query("UPDATE apps SET folderId = NULL, isEvictedFromMainDrawer = 0 WHERE componentKey IN (:keys)")
    suspend fun evictAppsBackToUnsorted(keys: List<String>)

    @Upsert
    suspend fun upsertAll(entries: List<AppEntry>)

    @Query("DELETE FROM apps WHERE componentKey = :componentKey")
    suspend fun deleteByKey(componentKey: String)
}
```

## **Grid & Theme Config (DataStore)**

```
package com.cass.launcher.core.theme

data class GridConfig(
    val columns: Int = 5,
    val rows: Int = 6,
    val horizontalPaddingDp: Float = 12f,
    val verticalPaddingDp: Float = 16f,
    val cellGapDp: Float = 6f,
    val iconSizeDp: Float = 52f,
    val labelSizeSp: Float = 11f,
    val showHomeLabels: Boolean = true,
    val showDock: Boolean = true
)

data class ThemePreset(
    val id: String,
    val name: String,
    val bgHex: String,
    val surfaceHex: String,
    val accentHex: String,
    val textPrimaryHex: String,
    val textMutedHex: String,
    val textureOverlay: String, // "NONE", "GRUNGE_METAL", "STATIC_GRAIN", "BURNT_PAPER"
    val settingsLayoutStyle: String // "RAW_TERMINAL", "CARD_STACK", "MINIMAL_LIST"
)

// Default Cass Theme — dark, tactile, zero corporate sheen
val VoidBlackPreset = ThemePreset(
    id = "void_black",
    name = "Void Black / Blood Oath",
    bgHex = "#0B0F0F",
    surfaceHex = "#1A1C1E",
    accentHex = "#981518",
    textPrimaryHex = "#F5F5F5",
    textMutedHex = "#A8A9AD",
    textureOverlay = "GRUNGE_METAL",
    settingsLayoutStyle = "RAW_TERMINAL"
)

val GunmetalPreset = ThemePreset(
    id = "gunmetal_ash",
    name = "Gunmetal & Ash",
    bgHex = "#141517",
    surfaceHex = "#2A2B2E",
    accentHex = "#4E4B51",
    textPrimaryHex = "#F5F5F5",
    textMutedHex = "#A8A9AD",
    textureOverlay = "STATIC_GRAIN",
    settingsLayoutStyle = "CARD_STACK"
)

val CleanStealthPreset = ThemePreset(
    id = "clean_stealth",
    name = "Stealth Clean",
    bgHex = "#0F1115",
    surfaceHex = "#181B22",
    accentHex = "#A8A9AD",
    textPrimaryHex = "#F5F5F5",
    textMutedHex = "#7E828A",
    textureOverlay = "NONE",
    settingsLayoutStyle = "MINIMAL_LIST"
)
```

# **4\. Architecture & Package Structure**

Feature-based Kotlin packages keep changes isolated. When you want to tweak folder shapes or drawer eviction at 2 AM, you only open one folder.

```
app/src/main/java/com/cass/launcher/
├── LauncherApp.kt                  // Application class, initializes AppContainer & IconCache
├── MainActivity.kt                 // Single-activity host, handles HOME intent & back press
├── core/
│   ├── di/AppContainer.kt          // Room DB, DataStore, LauncherAppsRepo, IconCache
│   ├── data/
│   │   ├── local/                  // LauncherDatabase, AppDao, FolderDao, HomeDao, entities
│   │   ├── repository/             // AppsSyncRepository, HomeLayoutRepository
│   │   └── preferences/            // SettingsDataStore (GridConfig, ThemePreset, toggles)
│   ├── icons/                      // Two-tier LruCache + disk PNG icon cache
│   ├── theme/                      // Void Black / Blood Oath palette, typography, textures
│   └── widgets/                    // AppWidgetHostManager & bind/resize helpers
├── feature/
│   ├── home/                       // HorizontalPager, strict grid cell renderer, dock, clock slot
│   ├── pages/                      // Page Manager modal (add, drag-reorder, delete pages)
│   ├── drawer/                     // App library, Unsorted/All toggle, search, bulk-select bar
│   ├── folders/                    // Folder overlay popup, inner grid, per-folder style inspector
│   ├── quickmenu/                  // Long-press home popup sheet (Home / Folders / Theme / Settings)
│   └── settings/                   // Selectable settings UI layouts, grid sliders, JSON backup
└── receivers/
    └── PinShortcutActivity.kt      // Captures LauncherApps.PinItemRequest for PWAs & shortcuts
```

# **5\. Key UX Flows**

## **5.1 Drawer Eviction & Bulk Sorting (1,000+ Apps)**

* Top segmented toggle: **Unsorted (N)** \| **All (Total)** \| **Folders**. The counter `N` drops in real time as you sort — instant visual proof you're clearing the backlog.  
* **Fast search bar** stays pinned at the top and filters across `labelLower` and `customLabel` in memory (`< 5 ms` for 1,500 items).  
* **Bulk sort mode:** Long-press any app in Unsorted to enter multi-select → tap 20 apps → tap **Move to Folder** in the bottom bar → pick an existing folder or create a new one → all 20 rows update atomically in Room and vanish from Unsorted immediately.  
* **Easy re-homing:** Inside any folder, long-press an icon → **Move to Another Folder** or **Return to Unsorted** (`isEvictedFromMainDrawer = false`).

## **5.2 Structured Grid Math (Zero Overlapping Labels)**

One4Home's free-form placement lets labels collide or tuck under neighbors. We eliminate that completely with deterministic cell math inside `BoxWithConstraints`:

```
val usableWidth = maxWidth - (config.horizontalPaddingDp.dp * 2)
val usableHeight = maxHeight - (config.verticalPaddingDp.dp * 2)
val cellWidth = (usableWidth - config.cellGapDp.dp * (config.columns - 1)) / config.columns
val cellHeight = (usableHeight - config.cellGapDp.dp * (config.rows - 1)) / config.rows
```

* Every app, folder, and shortcut claims an integer `(gridRow, gridCol)` slot; widgets claim `(gridRow, gridCol, rowSpan, colSpan)` with collision checking before drop.  
* Each cell reserves fixed vertical space for icon (`iconSizeDp`), a `4.dp` gap, and a single/two-line `Text` with `maxLines = 1` \+ `TextOverflow.Ellipsis` inside `cellHeight`. It is mathematically impossible for a label to bleed into the next row.  
* Tuning sliders in Settings adjust `horizontalPaddingDp`, `verticalPaddingDp`, `cellGapDp`, `iconSizeDp`, and `labelSizeSp` with live preview.

## **5.3 Multi-Page `HorizontalPager` Home Screen**

* Page 0 reserves the top `2` rows for your **clock widget slot** (tap to bind any clock widget or use the built-in distressed digital/typewriter clock).  
* **Page Manager** (accessible from the long-press popup menu): shows mini thumbnails of every page, **\+ Add Page** button, drag-to-reorder handles updating `pageOrder`, and **Delete Page** (with a one-tap option to either keep items in Unsorted or migrate them to Page 0).  
* `HomePageEntity` rows drive the pager count directly — adding a page for a fresh batch of web app shortcuts takes one tap.

## **5.4 Long-Press Home Quick-Action Popup**

* Long-press any empty grid cell on any home page to pop up a dark, high-contrast quick-action sheet anchored near your thumb:  
  * **Add Widget / Clock Slot**  
  * **Manage Pages** (Add / Reorder / Delete)  
  * **Folder Library** (Jump straight to sorting & eviction)  
  * **Theme & Aesthetic** (Void Black, Gunmetal, Clean \+ texture toggle)  
  * **Grid & Padding Sliders**  
  * **Full Settings**

## **5.5 Per-Folder & Per-App Style Inspector**

* Long-press a folder or app icon → **Customize** opens a live-preview bottom sheet:  
  * **Shape:** Circle, Squircle, Cut Corner (biker-industrial chamfer), Hex  
  * **Icon Overlay / Cover:** Pick an image from gallery or custom tinted glyph over the folder preview  
  * **Badge Style:** None, Blood Oath dot (`#981518`), or numeric count  
  * **Colors & Surface:** Custom background hex, opacity slider, optional blur backdrop (`RenderEffect` on Android 12+)  
  * **Typography & Inner Grid:** Custom label text, hide/show labels, inner folder columns (`3`–`6`)

## **5.6 Aesthetic & Selectable Settings Layouts**

* **Default theme — Void Black / Blood Oath:** `#0B0F0F` Void Black base, `#981518` Blood Oath accents, `#4E4B51` Gunmetal Gray dividers/borders, `#F5F5F5` Ghost Skin primary text, `#A8A9AD` Aftermath Ash muted metadata, subtle distressed grain/metal PNG overlay (low alpha so readability stays razor sharp).  
* **3 selectable Settings UI layouts** (trimmed from One4Home's 5–6 down to the ones worth maintaining):  
  * **Raw Terminal:** Dense, monospace-accented list with crisp `#4E4B51` hairlines  
  * **Card Stack:** Grouped dark cards with bold accent left-borders  
  * **Minimal List:** Ultra-clean, distraction-free rows

# **6\. Minimal `AndroidManifest.xml` & Gradle Setup**

## **`AndroidManifest.xml`**

Because this is a sideloaded personal APK, `QUERY_ALL_PACKAGES` is totally fair game — no Google Play declaration form to fight with.

```
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- Needed for enumerating 1,000+ installed apps reliably on Android 11+ -->
    <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />
    <!-- Needed for binding home screen widgets -->
    <uses-permission android:name="android.permission.BIND_APPWIDGET" />
    <!-- Optional: haptic feedback on long-press & grid snap -->
    <uses-permission android:name="android.permission.VIBRATE" />

    <application
        android:name=".LauncherApp"
        android:allowBackup="true"
        android:label="Blackout Home"
        android:supportsRtl="true"
        android:theme="@style/Theme.BlackoutHome">

        <activity
            android:name=".MainActivity"
            android:clearTaskOnLaunch="true"
            android:exported="true"
            android:launchMode="singleTask"
            android:stateNotNeeded="true"
            android:windowSoftInputMode="adjustPan">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.HOME" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
        </activity>

        <!-- Catches PWA & Chrome "Add to Home Screen" pinned shortcuts -->
        <activity
            android:name=".receivers.PinShortcutActivity"
            android:exported="true"
            android:theme="@android:style/Theme.Translucent.NoTitleBar">
            <intent-filter>
                <action android:name="android.content.pm.action.CONFIRM_PIN_SHORTCUT" />
            </intent-filter>
        </activity>

    </application>
</manifest>
```

## **Starter Dependencies (`app/build.gradle.kts`)**

```
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.cass.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cass.launcher"
        minSdk = 29 // Android 10+; Galaxy S24 FE runs modern Android easily
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-mvp"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Room (database + coroutine Flow support)
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore Preferences (theme & grid config)
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // JSON backup/export
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
}
```

*(Note: When you create the project in Android Studio, keep whatever newer Gradle/AGP/Compose BOM versions the New Project wizard drops in, then just add Room \+ KSP \+ DataStore \+ kotlinx-serialization.)*

# **7\. Performance Notes for 1,000+ Apps**

Most DIY launchers choke the first time you fling the drawer with 1,000+ icons. Build these five habits in from day one:

1. **Never rescan the world on `onResume()`:** Do one full `LauncherApps.getActivityList()` sync on cold start in `Dispatchers.IO`, upsert into Room, and from then on register a `LauncherApps.Callback` for incremental `onPackageAdded`, `onPackageRemoved`, and `onPackageChanged` events.  
2. **Two-tier icon cache (Memory \+ Disk):**  
   * Convert every `Drawable` once to a sized `Bitmap` (e.g., `168×168 px` — plenty sharp for S24 FE density).  
   * Store raw PNGs in `context.cacheDir/icons/{hash}.png` and keep hot bitmaps in an `LruCache<String, Bitmap>` sized to \~`32 MB`.  
   * UI composables read async from the cache by `componentKey` and never call `loadIcon()` on the main thread.  
3. **Stable keys in `LazyVerticalGrid`:** Always pass `key = { it.componentKey }` and `contentType = { "app_icon" }`. Without stable keys, evicting 1 app forces Compose to recompose hundreds of cells.  
4. **Pre-normalize search fields:** Filtering `it.labelLower.contains(queryLower)` avoids running `lowercase()` and regex allocations on 1,000+ strings on every keystroke.  
5. **Test a `release` or non-debuggable build before judging scroll speed:** Jetpack Compose debug builds run noticeably slower than release builds on the S24 FE. Once the MVP works, build with R8 minification enabled to see true 120Hz fluidity.

# **8\. Concrete First-Weekend Build Roadmap**

## **Setup (Windows 11 \+ HP `15-fd0xxx` \+ Galaxy S24 FE)**

1. Install **Android Studio** (default SDK \+ Platform Tools) on Windows 11\.  
2. On the **Galaxy S24 FE:** Settings → About phone → Software information → tap **Build number** 7 times to unlock Developer options → enable **USB debugging**.  
3. Plug the S24 FE into the HP laptop via USB, allow the RSA debugging prompt on the phone, and confirm Android Studio sees your device in the toolbar.  
4. Create a new **Empty Activity (Compose)** project named `Blackout Home` with package `com.cass.launcher`.

## **Friday Night (2–3 hrs) — Skeleton & App Sync**

* Drop in `AndroidManifest.xml`, Room database, `AppDao`, and `LauncherApps` sync on `Dispatchers.IO`.  
* Build the two-tier icon cache.  
* **Ship check:** App installs on S24 FE, loads all 1,000+ apps without ANR/jank, and prints the exact app count at the top of a plain `LazyVerticalGrid`.

## **Saturday (4–6 hrs) — Eviction Drawer & Multi-Page Home Grid**

* Build `FolderEntity` \+ folder creation dialog \+ **Unsorted (N) \| All \| Folders** segmented toggle.  
* Add bulk multi-select → **Move to Folder** (setting `isEvictedFromMainDrawer = true`) and **Return to Unsorted**.  
* Build the `HorizontalPager` home screen with strict `cols × rows` cell math and Page Manager (add/reorder/delete pages).  
* **Ship check:** You can sort 30 apps into folders, watch them disappear from Unsorted, and flip across 3 home pages.

## **Sunday (3–5 hrs) — Quick Menu, Theme, & Clock Widget Slot**

* Wire up the **Void Black / Blood Oath** default theme \+ `GridConfig` padding sliders in DataStore.  
* Add the long-press empty-space quick-action popup menu.  
* Add the built-in top clock widget slot \+ `AppWidgetHost` binding for real Android widgets.  
* Wire up `PinShortcutActivity` so Chrome PWAs / web shortcuts land cleanly on a home page.  
* Build a signed or debug APK (`Build → Build APK(s)`) and set **Blackout Home** as your default home app on the S24 FE for a real-world test week.

# **9\. Known Android & Samsung Gotchas**

* **Android 14 / 15 / 16 gesture navigation with 3rd-party launchers:** Google keeps the QuickStep recents animation tightly coupled to the stock launcher (One UI Home). Expect a tiny micro-pause or brief flash when swiping home from an app on third-party launchers — it's an OS limitation, not a bug in your Compose code. Keep `launchMode="singleTask"` and avoid heavy work in `onResume()` to make it as snappy as Android allows.  
* **`BIND_APPWIDGET` permission reality check:** Even if declared in the manifest, Android will not grant `BIND_APPWIDGET` silently to sideloaded apps. Always launch `AppWidgetManager.ACTION_APPWIDGET_BIND` via `ActivityResultContracts.StartActivityForResult` when the user picks a widget so the system confirmation dialog fires cleanly.  
* **Samsung One UI quirks on S24 FE:**  
  * *Aggressive battery management:* Go to Settings → Apps → Blackout Home → Battery → set to **Unrestricted** so One UI doesn't kill your launcher process and reload your icon cache every morning.  
  * *Default Home resets:* Some One UI updates nudge the default home app back to One UI Home; just re-select Blackout Home in Settings → Apps → Choose default apps → Home app.  
  * *Dual Messenger / Work Profile / Secure Folder:* `LauncherApps.getActivityList(null, userHandle)` must iterate over `UserManager.userProfiles` if you want cloned or work apps visible — store `userSerial` inside `componentKey` from day one so they never collide.  
* **PWA & pinned shortcut persistence:** Chrome and Samsung Internet send `LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT` to add web app shortcuts. Catch it in `PinShortcutActivity`, call `pinItemRequest.accept()`, persist the returned `shortcutId` \+ `packageName` in Room with `isPwaOrShortcut = true`, and launch it later via `launcherApps.startShortcut(...)` instead of `startActivity()`.  
* **Keep One UI Home enabled as your safety net:** Never disable the stock launcher via ADB while testing. If a midnight refactor crashes `MainActivity`, you want an instant fallback without fighting recovery commands.

