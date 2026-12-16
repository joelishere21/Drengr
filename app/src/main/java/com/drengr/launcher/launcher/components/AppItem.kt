package com.drengr.launcher.launcher.components

import android.app.ActivityOptions
import android.graphics.Rect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Shortcut
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.drengr.launcher.core.designsystem.DrengrTheme
import com.drengr.launcher.core.designsystem.onWallpaper
import com.drengr.launcher.core.domain.AppInfo
import com.drengr.launcher.feature.applications.AppCategoriesDialog
import com.drengr.launcher.launcher.LocalAppInteractions
import com.drengr.launcher.launcher.LocalAppMembership
import com.drengr.launcher.launcher.LocalNotificationDots

enum class AppItemStyle { Grid, List, IconOnly }

private const val DRAGGED_SCALE = 1.1f

/**
 * An app tile: tap to launch (with a reveal animation), long-press for actions. With [slot], holding
 * and dragging moves it within its grid; the actions then open on release if it wasn't dragged.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppItem(
    app: AppInfo,
    modifier: Modifier = Modifier,
    style: AppItemStyle = AppItemStyle.Grid,
    iconSize: Dp = 52.dp,
    slot: ReorderSlot? = null,
) {
    val interactions = LocalAppInteractions.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    // Only read when tapped, so a plain holder: no state write on every scroll frame.
    val placed = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var menuOpen by remember { mutableStateOf(false) }
    // The menu is built on first long-press, not for every tile, and kept for its close animation.
    var menuUsed by remember { mutableStateOf(false) }
    var renaming by rememberSaveable(app.key) { mutableStateOf(false) }
    var pickingCategories by rememberSaveable(app.key) { mutableStateOf(false) }

    val openMenu = {
        menuUsed = true
        menuOpen = true
    }

    val interaction = Modifier
        .onPlaced { placed[0] = it }
        .clip(DrengrTheme.shapes.medium)
        .combinedClickable(
            onClickLabel = "Open ${app.label}",
            onLongClickLabel = if (slot == null) "App actions" else null,
            onClick = {
                val bounds = placed[0]?.takeIf { it.isAttached }?.boundsInWindow()
                if (bounds != null) {
                    val rect = Rect(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt())
                    val options = ActivityOptions.makeClipRevealAnimation(
                        view, rect.left, rect.top, rect.width(), rect.height(),
                    ).toBundle()
                    interactions.launch(app, rect, options)
                } else {
                    interactions.launch(app)
                }
            },
            onLongClick = if (slot != null) null else {
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    openMenu()
                }
            },
        )
        // Inside the clickable, so a finished drag uses up the release and doesn't launch the app.
        .then(if (slot != null) Modifier.reorderGesture(slot, app.key, openMenu) else Modifier)

    Box(if (slot != null) modifier.reorderPlacement(slot) else modifier) {
        when (style) {
            AppItemStyle.Grid -> Column(
                modifier = interaction
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppIcon(app, iconSize)
                Spacer(Modifier.height(6.dp))
                Text(
                    app.label,
                    style = DrengrTheme.typography.caption.onWallpaper(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            AppItemStyle.List -> Row(
                modifier = interaction
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(app, 40.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.label, style = DrengrTheme.typography.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(app.categoryLabel.ifEmpty { null }, "Work".takeIf { app.isWorkProfile })
                            .joinToString(" · ").ifEmpty { "App" },
                        style = DrengrTheme.typography.caption,
                        color = DrengrTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            AppItemStyle.IconOnly -> Box(
                modifier = interaction.padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(app, iconSize)
            }
        }
        if (menuUsed) {
            AppActionsMenu(
                app = app,
                expanded = menuOpen,
                onDismiss = { menuOpen = false },
                onRename = { renaming = true },
                onCategories = { pickingCategories = true },
            )
        }
        if (pickingCategories) {
            AppCategoriesDialog(
                app = app,
                categories = LocalAppMembership.current.categories,
                onSetMember = { id, member -> interactions.setInCategory(app, id, member) },
                onCreate = { interactions.createCategory(it, app) },
                onDismiss = { pickingCategories = false },
            )
        }
        if (renaming) {
            RenameAppDialog(
                app = app,
                onRename = { interactions.rename(app, it) },
                onDismiss = { renaming = false },
            )
        }
    }
}

/** Hold and drag to move the tile; hold and release opens the menu. TalkBack gets both as actions. */
@Composable
private fun Modifier.reorderGesture(slot: ReorderSlot, appKey: String, openMenu: () -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    val state = slot.state
    val currentSlot by rememberUpdatedState(slot)
    val scale = if (state.isDragged(slot)) DRAGGED_SCALE else 1f
    return this
        .semantics {
            onLongClick("App actions") {
                openMenu()
                true
            }
            customActions = buildList {
                if (slot.index > 0) {
                    add(CustomAccessibilityAction("Move earlier") {
                        state.move(slot.index, slot.index - 1)
                        true
                    })
                }
                if (slot.index < slot.count - 1) {
                    add(CustomAccessibilityAction("Move later") {
                        state.move(slot.index, slot.index + 1)
                        true
                    })
                }
            }
        }
        .pointerInput(state, appKey) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    state.start(currentSlot, size)
                },
                onDrag = { _, delta -> state.drag(delta, viewConfiguration.touchSlop) },
                onDragEnd = { if (!state.drop()) openMenu() },
                onDragCancel = state::cancel,
            )
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

@Composable
fun AppIcon(app: AppInfo, size: Dp, modifier: Modifier = Modifier) {
    val interactions = LocalAppInteractions.current
    var icon: ImageBitmap? by remember(app.key) { mutableStateOf(interactions.cachedIcon(app)) }
    LaunchedEffect(app.key) {
        if (icon == null) icon = interactions.loadIcon(app)
    }
    val hasDot = app.notificationKey in LocalNotificationDots.current
    Box(modifier.size(size)) {
        val bitmap = icon
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.fillMaxSize())
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(size * 0.3f))
                    .background(DrengrTheme.colors.surfaceElevated),
            )
        }
        if (hasDot) NotificationDot(size, Modifier.align(Alignment.TopEnd))
    }
}

/** Accent dot with a dark ring so it stands out against any icon. */
@Composable
private fun NotificationDot(iconSize: Dp, modifier: Modifier = Modifier) {
    val dot = (iconSize * 0.26f).coerceIn(10.dp, 16.dp)
    Box(
        modifier
            .size(dot)
            .clip(CircleShape)
            .background(DrengrTheme.colors.background)
            .padding(2.dp)
            .clip(CircleShape)
            .background(DrengrTheme.colors.accent)
            .semantics { contentDescription = "Has notifications" },
    )
}

@Composable
private fun AppActionsMenu(
    app: AppInfo,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onCategories: () -> Unit,
) {
    val interactions = LocalAppInteractions.current
    val membership = LocalAppMembership.current
    val shortcuts = remember(expanded, app.key) {
        if (expanded) interactions.shortcuts(app) else emptyList()
    }
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        Text(
            if (app.isRenamed) "${app.label} (${app.originalLabel})" else app.label,
            style = DrengrTheme.typography.label,
            color = DrengrTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        shortcuts.forEach { shortcut ->
            DropdownMenuItem(
                text = { Text(shortcut.label) },
                leadingIcon = { Icon(Icons.Outlined.Shortcut, null) },
                onClick = {
                    onDismiss()
                    interactions.launchShortcut(shortcut)
                },
            )
        }
        if (shortcuts.isNotEmpty()) HorizontalDivider(color = DrengrTheme.colors.divider)
        val isFavorite = app.key in membership.favorites
        DropdownMenuItem(
            text = { Text(if (isFavorite) "Remove from favorites" else "Add to favorites") },
            leadingIcon = { Icon(if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarOutline, null) },
            onClick = {
                onDismiss()
                interactions.toggleFavorite(app)
            },
        )
        val inDock = app.key in membership.dock
        DropdownMenuItem(
            text = { Text(if (inDock) "Remove from dock" else "Add to dock") },
            leadingIcon = { Icon(Icons.Outlined.Dock, null) },
            onClick = {
                onDismiss()
                interactions.toggleDock(app)
            },
        )
        val dockIndex = membership.dockOrder.indexOf(app.key)
        if (dockIndex > 0) {
            DropdownMenuItem(
                text = { Text("Move left in dock") },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) },
                onClick = {
                    onDismiss()
                    interactions.moveInDock(app, -1)
                },
            )
        }
        if (dockIndex >= 0 && dockIndex < membership.dockOrder.lastIndex) {
            DropdownMenuItem(
                text = { Text("Move right in dock") },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, null) },
                onClick = {
                    onDismiss()
                    interactions.moveInDock(app, 1)
                },
            )
        }
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
            onClick = {
                onDismiss()
                onRename()
            },
        )
        DropdownMenuItem(
            text = { Text("Categories") },
            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Label, null) },
            onClick = {
                onDismiss()
                onCategories()
            },
        )
        val isHidden = app.key in membership.hidden
        DropdownMenuItem(
            text = { Text(if (isHidden) "Unhide" else "Hide") },
            leadingIcon = { Icon(if (isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, null) },
            onClick = {
                onDismiss()
                interactions.setHidden(app, !isHidden)
            },
        )
        DropdownMenuItem(
            text = { Text("App info") },
            leadingIcon = { Icon(Icons.Outlined.Info, null) },
            onClick = {
                onDismiss()
                interactions.openAppInfo(app)
            },
        )
        DropdownMenuItem(
            text = { Text("Uninstall") },
            leadingIcon = { Icon(Icons.Outlined.Delete, null) },
            onClick = {
                onDismiss()
                interactions.uninstall(app)
            },
        )
    }
}
