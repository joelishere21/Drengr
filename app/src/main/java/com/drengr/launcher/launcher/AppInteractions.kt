package com.drengr.launcher.launcher

import android.graphics.Rect
import android.os.Bundle
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import com.drengr.launcher.core.domain.AppCategory
import com.drengr.launcher.core.domain.AppInfo
import com.drengr.launcher.core.domain.AppShortcut

/** App operations available to any screen that shows app icons. */
@Stable
interface AppInteractions {
    fun cachedIcon(app: AppInfo): ImageBitmap?
    suspend fun loadIcon(app: AppInfo): ImageBitmap?
    fun launch(app: AppInfo, sourceBounds: Rect? = null, options: Bundle? = null)
    fun toggleFavorite(app: AppInfo)
    /** [keys] are favorites in their new order; favorites not listed keep their places. */
    fun reorderFavorites(keys: List<String>)
    fun toggleDock(app: AppInfo)
    /** Moves a dock app left (negative) or right (positive). */
    fun moveInDock(app: AppInfo, delta: Int)
    /** null restores the app's own name. */
    fun rename(app: AppInfo, label: String?)
    fun setHidden(app: AppInfo, hidden: Boolean)
    fun setInCategory(app: AppInfo, categoryId: String, member: Boolean)
    /** Creates a category named [name] holding [app]. */
    fun createCategory(name: String, app: AppInfo)
    fun openAppInfo(app: AppInfo)
    fun uninstall(app: AppInfo)
    fun shortcuts(app: AppInfo): List<AppShortcut>
    fun launchShortcut(shortcut: AppShortcut)
}

val LocalAppInteractions = staticCompositionLocalOf<AppInteractions> {
    error("AppInteractions not provided")
}

/** Favorite/dock/hidden membership, so app menus can show the right toggle labels. */
data class AppMembership(
    val favorites: Set<String> = emptySet(),
    val dock: Set<String> = emptySet(),
    /** Dock keys left to right, for move-left/right availability. */
    val dockOrder: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    /** The user's categories, for the app menu's category picker. */
    val categories: List<AppCategory> = emptyList(),
)

val LocalAppMembership = compositionLocalOf { AppMembership() }

/** [AppInfo.notificationKey]s of apps that should show a notification dot. */
val LocalNotificationDots = compositionLocalOf { emptySet<String>() }
