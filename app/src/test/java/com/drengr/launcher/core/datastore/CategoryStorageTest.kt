package com.drengr.launcher.core.datastore

import com.drengr.launcher.core.domain.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryStorageTest {
    @Test fun roundTripsInOrder() {
        val categories = listOf(
            AppCategory("b", "Work", setOf("com.x/.Main#0", "com.y/.Main#10")),
            AppCategory("a", "Empty"),
        )
        assertEquals(categories, decodeCategories(encodeCategories(categories)))
    }

    @Test fun badEntriesAreSkipped() {
        assertTrue(decodeCategories("nope").isEmpty())
        val decoded = decodeCategories(
            """[{"id":"a","name":"One"},{"id":"a","name":"Dup id"},{"id":"c","name":"one"},{"id":"d","name":" "},{"name":"No id"}]""",
        )
        assertEquals(listOf(AppCategory("a", "One")), decoded)
    }
}
