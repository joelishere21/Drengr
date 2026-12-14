package com.drengr.launcher.core.domain

import androidx.compose.runtime.Immutable
import com.drengr.launcher.core.common.moving

/** What Drengr guesses an app is, from its metadata. Seeds the categories until the user edits them. */
enum class DetectedCategory(val label: String) {
    Communication("Communication"),
    Productivity("Productivity"),
    Finance("Finance"),
    Media("Media"),
    Photography("Photography"),
    Development("Development"),
    Utilities("Utilities"),
    Games("Games"),
}

/** A user-defined group of apps. An app can be in any number of categories, or none. */
@Immutable
data class AppCategory(
    val id: String,
    val name: String,
    /** App keys ([AppInfo.key]). May include apps that are hidden or no longer installed. */
    val apps: Set<String> = emptySet(),
)

const val MAX_CATEGORY_NAME_LENGTH = 24

/** One line, trimmed, at most [MAX_CATEGORY_NAME_LENGTH] characters. */
fun normalizeCategoryName(raw: String): String =
    raw.replace(Regex("\\s+"), " ").trim().take(MAX_CATEGORY_NAME_LENGTH).trim()

/** Pure edits on a category list. Invalid edits (blank or duplicate names, unknown ids) change nothing. */
object AppCategories {

    /** The user's categories, or, until they edit any, one per detected kind in use. */
    fun effective(saved: List<AppCategory>?, apps: List<AppInfo>): List<AppCategory> = saved ?: detected(apps)

    /** One category per [DetectedCategory] that has apps, in the enum's order. */
    fun detected(apps: List<AppInfo>): List<AppCategory> {
        val byKind = apps.groupBy { it.detectedCategory }
        return DetectedCategory.entries.mapNotNull { kind ->
            val members = byKind[kind] ?: return@mapNotNull null
            AppCategory(id = kind.name.lowercase(), name = kind.label, apps = members.mapTo(LinkedHashSet()) { it.key })
        }
    }

    /** True if [name] is usable for a category: not blank and not already taken by another one. */
    fun isValidName(list: List<AppCategory>, name: String, exceptId: String? = null): Boolean {
        val clean = normalizeCategoryName(name)
        return clean.isNotEmpty() && list.none { it.id != exceptId && it.name.equals(clean, ignoreCase = true) }
    }

    fun add(list: List<AppCategory>, id: String, name: String, apps: Set<String> = emptySet()): List<AppCategory> {
        if (!isValidName(list, name) || list.any { it.id == id }) return list
        return list + AppCategory(id, normalizeCategoryName(name), apps)
    }

    /** Renames [id] and replaces its apps in one step. */
    fun update(list: List<AppCategory>, id: String, name: String, apps: Set<String>): List<AppCategory> {
        if (!isValidName(list, name, exceptId = id)) return list
        return list.map { if (it.id == id) it.copy(name = normalizeCategoryName(name), apps = apps) else it }
    }

    fun delete(list: List<AppCategory>, id: String): List<AppCategory> = list.filter { it.id != id }

    fun move(list: List<AppCategory>, id: String, delta: Int): List<AppCategory> {
        val category = list.firstOrNull { it.id == id } ?: return list
        return list.moving(category, delta)
    }

    /** Puts [appKey] in category [id], or takes it out. */
    fun setMember(list: List<AppCategory>, id: String, appKey: String, member: Boolean): List<AppCategory> =
        list.map { c ->
            if (c.id != id) c else c.copy(apps = if (member) c.apps + appKey else c.apps - appKey)
        }

    /** "Games" or "Games, Media": the names of the categories holding each app, in category order. */
    fun labelsByApp(list: List<AppCategory>): Map<String, String> {
        val names = HashMap<String, MutableList<String>>()
        list.forEach { c -> c.apps.forEach { key -> names.getOrPut(key) { mutableListOf() } += c.name } }
        return names.mapValues { it.value.joinToString(", ") }
    }
}

/** Shows which categories each app is in, as [AppInfo.categoryLabel]. */
fun List<AppInfo>.withCategoryLabels(categories: List<AppCategory>): List<AppInfo> {
    val labels = AppCategories.labelsByApp(categories)
    return map { app ->
        val label = labels[app.key].orEmpty()
        if (label == app.categoryLabel) app else app.copy(categoryLabel = label)
    }
}

/** The user's names and categories applied to the installed apps. */
fun List<AppInfo>.customized(settings: UserSettings): List<AppInfo> =
    withCustomLabels(settings.appLabels).withCategoryLabels(AppCategories.effective(settings.appCategories, this))
