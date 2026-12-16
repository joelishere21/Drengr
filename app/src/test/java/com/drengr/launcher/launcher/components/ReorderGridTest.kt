package com.drengr.launcher.launcher.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ReorderGridTest {
    // 7 tiles in 4 columns, each 100 x 50.
    private fun target(from: Int, dx: Float, dy: Float) = ReorderGrid.target(from, 7, 4, dx, dy, 100, 50)

    @Test fun smallDragsStayPut() = assertEquals(1, target(1, 40f, -20f))

    @Test fun movesAcrossColumnsAndRows() {
        assertEquals(3, target(1, 190f, 0f))
        assertEquals(5, target(1, 0f, 45f))
        assertEquals(0, target(5, -100f, -50f))
    }

    @Test fun staysInsideTheGrid() {
        assertEquals(0, target(1, -900f, -900f))
        assertEquals(6, target(3, 0f, 50f)) // the empty cell after the last tile
        assertEquals(6, target(0, 900f, 900f))
    }

    @Test fun othersCloseTheGapAndMakeRoom() {
        assertEquals(listOf(0, 1, 1, 2, 4), (0..4).map { ReorderGrid.shifted(it, from = 1, to = 3) })
        assertEquals(listOf(0, 2, 3, 3, 4), (0..4).map { ReorderGrid.shifted(it, from = 3, to = 1) })
    }
}
