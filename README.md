# Drengr — Android Launcher

> A smarter home for Android. Native Kotlin + Jetpack Compose, Omarchy-inspired, blue accent (`#579BFF`).

A drengr is an Old Norse word used in Viking-Age Scandinavia to describe a man of high honor, courage, integrity, and fair play.

## Status: Alpha 0.1 (Milestones 1, 2 and most of 4)

| Alpha 0.1 criterion | State |
|---|---|
| Installable APK, selectable as the default Home app | ✅ HOME intent filter + RoleManager prompt in Settings |
| Five swipeable pages with a page indicator | ✅ Home · Applications · Productivity · System · Media, plus an optional Smart home page |
| Working Home screen and persistent dock | ✅ Clock, date, weather, next alarm, agenda, open tasks, latest note, favorites over your wallpaper; dock with 4 apps + Apps + Command Center (reorder from an app's long-press menu or Settings → Dock); Productivity page has the next 7 days of events, tasks, notes and recent documents |
| App discovery, icons, search, favorites, launching | ✅ LauncherApps (incl. work profile), fuzzy search, categories, grid/list, long-press menu, app shortcuts, rename and hide apps |
| Blue theme applied consistently | ✅ Central design tokens; 6 accents selectable |
| Command Center opens/closes, launches apps, runs actions | ✅ Overlay (dock button or swipe up on Home), ~30 built-in actions |
| Navigation and preferences persist across restarts | ✅ DataStore (last page, favorites, dock, page order, theme, recents, note) |
| Test on the S25 Ultra and one more device profile | ⏳ Needs you: see "Install on your phone" |

Not done yet (later milestones): Android widget hosting.

**Tablets and landscape:** layouts follow the window size (so split screen and DeX work too). Phones in
portrait look as before, and they stay in portrait when turned sideways (Settings too); tablets and unfolded
foldables rotate. Landscape-shaped windows split Home into two columns: clock, weather, alarm and favorites on
the left, agenda, tasks and note on the right (short windows scroll the right column, which then holds the
favorites). A tablet in portrait keeps one wide column. The app grid adds columns as the screen
gets wider, keeping icons about phone-sized; list view shows rows side by side. On tablets the dock is a
centered bar with room for 6 apps (phones show the first 4). The other pages put their sections side by
side (Productivity: week | note and actions; Media: player | output and apps), System and Smart home lay
their cards out two or three across, Command Center becomes a centered panel and Settings a centered column.

**Wallpaper:** the system wallpaper shows behind every page. Settings → Appearance has "Change wallpaper" and a dimming slider (0–100 %, default 40 %; 100 % gives the original solid background). Scrolling wallpapers follow the pager.

**Agenda (Home):** the next 3 events from every calendar on the phone (Google, Samsung, Exchange…), read
locally via `CalendarContract`, updated live when calendars change. Calendar access is requested the first
time the Agenda card is tapped. Tap an event to open it, or the header to open the calendar app.

**Tasks and notes:** a simple task list (Productivity → Tasks; open ones also show on Home, where you can
check them off) and any number of notes (Productivity → Notes, or the note card on Home). Long-press a task
to edit, reorder or delete it. Notes open in a full-screen editor and save as you type; an empty note is
discarded. Both stay on the phone and are included in settings exports. Your old quick note became the
first note.

**Command Center search** covers apps, actions, notes and open tasks, and offers "Add task" and "New
note" for whatever you typed (Enter still searches the web when nothing else matches). Contacts are
searched too once you turn on **Settings → Command Center → Search contacts**, which is when contacts
access is asked for; contacts are read on the phone, never copied. That section can also clear the Recent list.

**Media extras:** "Recently played" lists the last 10 tracks or episodes, recorded from media sessions
while notification access is on (Android shares no listening history, so it only knows what played since),
kept on the phone, out of exports, with a Clear button. Tap one to open the app it played in. Installed
podcast apps get their own section with their app shortcuts.

**Recent documents (Productivity):** tap **Add** to pin files with the system file picker; Drengr keeps
access to exactly those files (up to 12) and nothing else. Tap one to open it in its app; long-press to
remove it, which also gives up Drengr's access. Files that were moved or deleted drop off the list when
tapped. The list stays on the phone and isn't part of settings exports.

**Weather (Home):** current conditions, high/low and rain chance from [Open-Meteo](https://open-meteo.com)
(free, no account or API key). Location is either approximate device location (asked for when you tap
"Show weather") or a city searched in **Settings → Weather**, where units and on/off also live.
Coordinates are rounded to ~1 km before being sent; results are cached for 30 minutes.
Tap the weather line to open Google's full forecast for the same place (in the Google app, or the browser
if it isn't installed).

## Gestures

- **Swipe left/right:** change page (no wraparound)
- **Home page, swipe up / swipe down / double-tap:** set in **Settings → Gestures**. Each can be off, open
  Command Center, or run any Command Center action (camera, flashlight, quick settings, a page…). Defaults:
  swipe up opens Command Center, swipe down pulls down the notifications, double-tap does nothing.
  "Leave screen edges to Android" (on by default) ignores swipes that start in Android's back-gesture strips.
- **Home page, long-press on empty space:** Settings (page editing)
- **Long-press an app:** shortcuts, favorite, dock (and move left/right when it's in the dock), rename, hide, app info, uninstall. Hidden apps leave the app list and suggestions but still turn up in Command Center search; unhide them in Settings → Hidden apps. A renamed app is still found by its original name.
- **Home button / Back:** close the overlay, then return to the Home page

## Build

Requires JDK 17–21 (not JDK 27 — AGP 8.7 doesn't support it) and the Android SDK (platform 35).

```bash
export JAVA_HOME=~/.local/share/mise/installs/java/temurin-21.0.13+9.0.LTS
export ANDROID_HOME=~/Android/Sdk
./gradlew assembleDebug          # → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # unit tests
./gradlew lintDebug              # Android lint
```

`local.properties` (git-ignored) points at the SDK.

Release builds (R8-shrunk, Play App Signing with an upload key): see [RELEASE.md](RELEASE.md).
What Drengr stores, sends and asks for: [PRIVACY.md](PRIVACY.md).

## Install on your phone (Galaxy S25 Ultra)

1. Turn on **Settings → About phone → Software information → tap Build number 7×** to enable Developer options.
2. Turn on **Developer options → USB debugging** and connect over USB (or use Wireless debugging).
3. `~/Android/Sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk`
4. Open Drengr, long-press Home → **Settings → Default Home app**, or use the Command Center action
   "Choose default Home app". To switch back: **Settings → Apps → Choose default apps → Home app**.

## Code layout

```
app/src/main/java/com/drengr/launcher/
├── LauncherApplication.kt           Hilt entry point
├── core/
│   ├── designsystem/                colors, typography, shapes, spacing, shared components
│   ├── datastore/                   SettingsRepository (DataStore + JSON export/import)
│   ├── domain/                      models: PageId, AppInfo, UserSettings…
│   └── common/                      FuzzyMatcher
├── integrations/                    Android API wrappers
│   ├── applications/                AppRepository (LauncherApps, icons, shortcuts)
│   ├── battery/  connectivity/  system/
│   ├── media/                       AudioController, MediaSessionRepository (now playing)
│   ├── notifications/               DrengrNotificationListener, dot counts
│   ├── govee/                       GoveeRepository (Govee cloud API: devices, state, control)
├── plugins/                         ActionRegistry, LauncherAction, FlashlightController
├── launcher/                        LauncherActivity, LauncherScreen (pager), ViewModel, Dock, PageIndicator, AppItem
└── feature/
    ├── home/  applications/  productivity/  system/  media/  smarthome/
    ├── commandcenter/               overlay + ranking ViewModel
    └── settings/                    SettingsActivity
```

**Principles (from the spec):** screens consume ViewModels and never write preferences directly. Android
APIs sit behind repositories. Command Center actions are trusted, built-in `LauncherAction`s registered in
`ActionRegistry`, each labeled **Direct** (the launcher does it itself) or **Settings/App** (hands off to
Android). Runtime permissions (calendar, approximate location, contacts) are requested only when the user taps the feature
that needs them; if Android stops showing the prompt, the next tap opens App info instead. Notification access
(Settings → Notifications & media, or the Media page) is optional: it powers notification dots and the Media
page's track, artwork, progress and seeking. Drengr keeps only per-app counts, never notification content.
The Smart home page talks to Govee's cloud API only after you paste your personal API key (Govee Home app →
Profile → Settings → Apply for API Key). The key stays on the phone and is left out of settings exports and Android backups;
Settings → Smart home removes it. Hide the page in Settings → Pages if you don't use Govee.

## Adding a Command Center action

Register a `LauncherAction` in `ActionRegistry.builtIns()`:

```kotlin
LauncherAction("id", "Label", "Description", ActionCategory.System, ActionKind.OpensSettings,
    Icons.Outlined.Something, keywords = listOf("alias")) { ctx -> ctx.launch(Intent(...)) }
```

It then shows up in Command Center search, and on the System or Productivity page if its category matches.
