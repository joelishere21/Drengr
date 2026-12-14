package com.drengr.launcher.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCategoriesTest {
    private val games = AppCategory("g", "Games", setOf("a", "b"))
    private val work = AppCategory("w", "Work", setOf("b"))
    private val list = listOf(games, work)

    @Test fun addsWithCleanName() {
        val added = AppCategories.add(list, "n", "  Daily \n stuff ", setOf("c"))
        assertEquals(AppCategory("n", "Daily stuff", setOf("c")), added.last())
    }

    @Test fun rejectsBlankAndDuplicateNames() {
        assertSame(list, AppCategories.add(list, "n", "  "))
        assertSame(list, AppCategories.add(list, "n", "games"))
        assertSame(list, AppCategories.update(list, "w", "GAMES", emptySet()))
    }

    @Test fun updateMayKeepItsOwnName() {
        val updated = AppCategories.update(list, "g", "games", setOf("z"))
        assertEquals(AppCategory("g", "games", setOf("z")), updated.first())
    }

    @Test fun deletesAndMoves() {
        assertEquals(listOf(work), AppCategories.delete(list, "g"))
        assertEquals(listOf(work, games), AppCategories.move(list, "g", 1))
        assertSame(list, AppCategories.move(list, "missing", 1))
    }

    @Test fun setsMembership() {
        val added = AppCategories.setMember(list, "w", "c", member = true)
        assertTrue("c" in added[1].apps)
        val removed = AppCategories.setMember(added, "g", "a", member = false)
        assertFalse("a" in removed[0].apps)
    }

    @Test fun labelsListEveryCategoryInOrder() {
        assertEquals(mapOf("a" to "Games", "b" to "Games, Work"), AppCategories.labelsByApp(list))
    }

    @Test fun savedCategoriesWinEvenWhenEmpty() {
        assertEquals(emptyList<AppCategory>(), AppCategories.effective(emptyList(), emptyList()))
    }
}
