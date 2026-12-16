package com.drengr.launcher.launcher.components

import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import com.drengr.launcher.core.common.moving
import com.drengr.launcher.core.domain.AppInfo
import kotlin.math.roundToInt

/** Index math for dragging a tile around a grid of equal cells, kept free of Compose for tests. */
object ReorderGrid {
    /** Where a tile from [from] lands after being dragged [dx], [dy] (dx positive = towards later columns). */
    fun target(from: Int, count: Int, columns: Int, dx: Float, dy: Float, cellWidth: Int, cellHeight: Int): Int {
        if (count <= 0 || cellWidth <= 0 || cellHeight <= 0) return from
        val column = (from % columns + (dx / cellWidth).roundToInt()).coerceIn(0, columns - 1)
        val row = (from / columns + (dy / cellHeight).roundToInt()).coerceIn(0, (count - 1) / columns)
        return (row * columns + column).coerceAtMost(count - 1)
    }

    /** The cell the tile at [index] makes room in while another is dragged from [from] to [to]. */
    fun shifted(index: Int, from: Int, to: Int): Int = when (index) {
        in (from + 1)..to -> index - 1
        in to until from -> index + 1
        else -> index
    }
}

/**
 * Hold-and-drag reordering for a grid of [AppItem]s. The list only changes on drop; until then
 * tiles are just drawn elsewhere, so the one under the finger stays composed and keeps its gesture.
 */
@Stable
class AppReorderState internal constructor(
    apps: List<AppInfo>,
    private val rtl: Boolean,
    private val onReorder: (List<String>) -> Unit,
) {
    /** The apps in the order to show. Updated on drop, before the new order has been saved. */
    var items by mutableStateOf(apps)
        private set

    private var dragged by mutableStateOf<ReorderSlot?>(null)
    private var offset by mutableStateOf(Offset.Zero)
    private var moved by mutableStateOf(false)
    private var cell = IntSize.Zero

    private val target by derivedStateOf {
        val slot = dragged
        when {
            slot == null -> -1
            !moved -> slot.index
            else -> ReorderGrid.target(
                slot.index, slot.count, slot.columns, if (rtl) -offset.x else offset.x, offset.y, cell.width, cell.height,
            )
        }
    }

    val isDragging: Boolean get() = dragged != null
    val dragOffset: Offset get() = if (moved) offset else Offset.Zero

    fun isDragged(slot: ReorderSlot): Boolean = dragged?.index == slot.index

    internal fun start(slot: ReorderSlot, cellSize: IntSize) {
        cell = cellSize
        offset = Offset.Zero
        moved = false
        dragged = slot
    }

    internal fun drag(delta: Offset, touchSlop: Float) {
        offset += delta
        if (offset.getDistance() > touchSlop) moved = true
    }

    /** Ends the drag. Returns false if the finger never moved, i.e. it was a plain long-press. */
    internal fun drop(): Boolean {
        val from = dragged?.index ?: return true
        val to = target
        val wasMoved = moved
        cancel()
        move(from, to)
        return wasMoved
    }

    internal fun cancel() {
        dragged = null
        moved = false
        offset = Offset.Zero
    }

    internal fun move(from: Int, to: Int) {
        val app = items.getOrNull(from) ?: return
        val reordered = items.moving(app, to - from)
        if (reordered == items) return
        items = reordered
        onReorder(reordered.map { it.key })
    }

    /** How far the tile in [slot] moves aside for the dragged one, in px. */
    internal fun shift(slot: ReorderSlot): Offset {
        val from = dragged?.index ?: return Offset.Zero
        if (slot.index == from) return Offset.Zero
        val to = ReorderGrid.shifted(slot.index, from, target)
        val dx = (to % slot.columns - slot.index % slot.columns) * cell.width.toFloat()
        val dy = (to / slot.columns - slot.index / slot.columns) * cell.height.toFloat()
        return Offset(if (rtl) -dx else dx, dy)
    }
}

/** A tile's place in a reorderable grid showing [count] apps in [columns] columns. */
@Immutable
data class ReorderSlot(val state: AppReorderState, val index: Int, val columns: Int, val count: Int)

/** [onReorder] gets every app key of [apps] in the new order. */
@Composable
fun rememberAppReorderState(apps: List<AppInfo>, onReorder: (List<String>) -> Unit): AppReorderState {
    val currentOnReorder by rememberUpdatedState(onReorder)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return remember(apps, rtl) { AppReorderState(apps, rtl) { currentOnReorder(it) } }
}

/** Draws the tile under the finger while dragged, or out of the way of the one that is. */
@Composable
internal fun Modifier.reorderPlacement(slot: ReorderSlot): Modifier {
    val state = slot.state
    val isDragged = state.isDragged(slot)
    val shift by animateOffsetAsState(state.shift(slot), label = "reorder")
    return this
        .zIndex(if (isDragged) 1f else 0f)
        .graphicsLayer {
            // Once dropped, the list itself has the new order: no offset, not even an animated one.
            val position = when {
                !state.isDragging -> Offset.Zero
                isDragged -> state.dragOffset
                else -> shift
            }
            translationX = position.x
            translationY = position.y
        }
}
