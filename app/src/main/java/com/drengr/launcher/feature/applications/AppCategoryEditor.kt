package com.drengr.launcher.feature.applications

import androidx.compose.runtime.Stable
import com.drengr.launcher.core.datastore.SettingsRepository
import com.drengr.launcher.core.domain.AppCategories
import com.drengr.launcher.core.domain.AppCategory
import com.drengr.launcher.integrations.applications.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Edits the user's app categories, from the launcher or Settings. The first edit saves the
 * detected categories as the user's own, so nothing they saw disappears.
 */
@Stable
@Singleton
class AppCategoryEditor @Inject constructor(
    private val settings: SettingsRepository,
    private val apps: AppRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun edit(change: (List<AppCategory>) -> List<AppCategory>) {
        scope.launch { settings.editAppCategories(AppCategories.detected(apps.apps.value), change) }
    }

    fun create(name: String, apps: Set<String> = emptySet()) =
        edit { AppCategories.add(it, UUID.randomUUID().toString(), name, apps) }

    fun update(id: String, name: String, apps: Set<String>) = edit { AppCategories.update(it, id, name, apps) }

    fun delete(id: String) = edit { AppCategories.delete(it, id) }

    fun move(id: String, delta: Int) = edit { AppCategories.move(it, id, delta) }

    fun setMember(id: String, appKey: String, member: Boolean) =
        edit { AppCategories.setMember(it, id, appKey, member) }

    fun resetToDetected() {
        scope.launch { settings.resetAppCategories() }
    }
}
