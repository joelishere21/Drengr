package com.drengr.launcher.core.domain

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import com.drengr.launcher.core.designsystem.AccentColor

enum class PageId(val title: String) {
    Home("Home"),
    Applications("Applications"),
    Productivity("Productivity"),
    System("System"),
    Media("Media"),
    SmartHome("Smart home"),
}

enum class AppLayout { Grid, List }

/** A launchable activity. [key] is stable across launches and unique across user profiles. */
@Immutable
data class AppInfo(
    val key: String,
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val user: UserHandle,
    /** Drengr's guess; the user's categories decide what the app is filed under. */
    val detectedCategory: DetectedCategory,
    val isWorkProfile: Boolean,
    /** The app's own name; [label] differs when the user renamed it. */
    val originalLabel: String = label,
    /** Names of the user's categories holding this app ("Games, Media"), or empty. */
    val categoryLabel: String = "",
) {
    val isRenamed: Boolean get() = label != originalLabel

    /** Package plus profile ("pkg#serial"): notifications belong to an app, not one activity. */
    val notificationKey: String get() = "$packageName#${key.substringAfterLast('#')}"
}

@Immutable
data class AppShortcut(
    val id: String,
    val label: String,
    val packageName: String,
    val user: UserHandle,
)

/** A place the user picked by name, for weather without location access. */
@Immutable
data class Place(val name: String, val latitude: Double, val longitude: Double)

@Immutable
data class UserSettings(
    val accent: AccentColor = AccentColor.Default,
    val favorites: List<String> = emptyList(),
    /** null until the user customizes the dock; the launcher then picks sensible defaults. */
    val dock: List<String>? = null,
    val pageOrder: List<PageId> = PageId.entries,
    val hiddenPages: Set<PageId> = emptySet(),
    val appLayout: AppLayout = AppLayout.Grid,
    val gridColumns: Int = 4,
    val lastPage: PageId = PageId.Home,
    /** Entries are "app:<key>" or "action:<id>", most recent first. */
    val recents: List<String> = emptyList(),
    val launchCounts: Map<String, Int> = emptyMap(),
    /** App keys left out of the app list and suggestions. They stay searchable in Command Center. */
    val hiddenApps: Set<String> = emptySet(),
    /** User-chosen names by app key. */
    val appLabels: Map<String, String> = emptyMap(),
    /** null until the user edits categories; detected ones are used until then. See [AppCategories.effective]. */
    val appCategories: List<AppCategory>? = null,
    /** Most recently edited first. The old single quick note becomes the first note. */
    val notes: List<Note> = emptyList(),
    /** In storage order; see [Tasks.ordered] for display order. */
    val tasks: List<TaskItem> = emptyList(),
    /** Command Center also searches contacts (needs contacts access, asked when turned on). */
    val searchContacts: Boolean = false,
    /** Command Center also searches notes and open tasks. */
    val searchNotesAndTasks: Boolean = true,
    /** null = follow the system 12/24-hour setting. */
    val use24Hour: Boolean? = null,
    /** Gesture → target, only for gestures the user changed. See [gestureTarget]. */
    val gestures: Map<HomeGesture, String> = emptyMap(),
    /** Ignore Home swipes that start at the screen's side edges, which belong to Android's back gesture. */
    val gestureEdgeGuard: Boolean = true,
    /** Dots on app icons for unread notifications. Needs notification access. */
    val notificationDots: Boolean = true,
    /** Govee device ids left off the Smart home page (and out of "All off"). */
    val hiddenGoveeDevices: Set<String> = emptySet(),
    /** Govee device ids in the user's order. Devices not listed follow in Govee's order. */
    val goveeDeviceOrder: List<String> = emptyList(),
    /** How strongly the launcher darkens the system wallpaper, 0–100 %. 100 hides it completely. */
    val wallpaperDim: Int = DEFAULT_WALLPAPER_DIM,
    val weatherEnabled: Boolean = true,
    /** null = use the device's approximate location. */
    val weatherPlace: Place? = null,
    /** null = follow the system's temperature unit. */
    val useFahrenheit: Boolean? = null,
) {
    /** What [gesture] does: a [GestureTargets] value or an action id. */
    fun gestureTarget(gesture: HomeGesture): String = gestures[gesture] ?: gesture.defaultTarget

    /** Ordered, visible pages. Home can never be hidden. */
    val visiblePages: List<PageId>
        get() = pageOrder.filter { it == PageId.Home || it !in hiddenPages }

    companion object {
        /** Most apps the dock holds (tablets show them all). */
        const val MAX_DOCK_APPS = 6
        /** Apps a phone-sized dock shows. */
        const val PHONE_DOCK_APPS = 4
        const val MAX_RECENTS = 10
        const val DEFAULT_WALLPAPER_DIM = 40
    }
}
