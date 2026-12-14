package com.drengr.launcher.feature.applications

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drengr.launcher.core.common.FuzzyMatcher
import com.drengr.launcher.core.designsystem.DrengrSearchField
import com.drengr.launcher.core.designsystem.DrengrTheme
import com.drengr.launcher.core.designsystem.LocalLauncherLayout
import com.drengr.launcher.core.domain.AppCategories
import com.drengr.launcher.core.domain.AppCategory
import com.drengr.launcher.core.domain.AppInfo
import com.drengr.launcher.core.domain.MAX_CATEGORY_NAME_LENGTH
import com.drengr.launcher.core.domain.normalizeCategoryName
import com.drengr.launcher.core.domain.searchKeywords

/**
 * Lists the user's categories: add, rename, reorder, delete, and pick each one's apps.
 * [customized] is false while the detected categories are in use.
 */
@Composable
fun CategoryManagerDialog(
    categories: List<AppCategory>,
    customized: Boolean,
    apps: List<AppInfo>,
    editor: AppCategoryEditor,
    loadIcon: suspend (AppInfo) -> ImageBitmap?,
    onDismiss: () -> Unit,
) {
    val colors = DrengrTheme.colors
    // null = closed; "" = a new category; otherwise the id being edited.
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val installed = remember(apps) { apps.mapTo(HashSet()) { it.key } }

    FullScreenDialog(title = "App categories", onDismiss = onDismiss) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        ) {
            item {
                Text(
                    "Categories are the filters on the Applications page. An app can be in several, " +
                        "or none. Long-press any app to change its categories.",
                    style = DrengrTheme.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (categories.isEmpty()) {
                item {
                    Text(
                        "No categories yet.",
                        style = DrengrTheme.typography.body,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            }
            items(categories, key = { it.id }) { category ->
                val index = categories.indexOf(category)
                val count = category.apps.count { it in installed }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(DrengrTheme.shapes.small)
                        .clickable { editingId = category.id }
                        .padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(category.name, style = DrengrTheme.typography.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (count == 1) "1 app" else "$count apps",
                            style = DrengrTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    IconButton(onClick = { editor.move(category.id, -1) }, enabled = index > 0) {
                        Icon(Icons.Outlined.KeyboardArrowUp, "Move ${category.name} up")
                    }
                    IconButton(onClick = { editor.move(category.id, 1) }, enabled = index < categories.lastIndex) {
                        Icon(Icons.Outlined.KeyboardArrowDown, "Move ${category.name} down")
                    }
                }
            }
            item {
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(DrengrTheme.shapes.small)
                        .clickable { editingId = "" }
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Add, null, tint = colors.accent)
                    Spacer(Modifier.width(12.dp))
                    Text("New category", style = DrengrTheme.typography.body, color = colors.accent)
                }
                if (customized) {
                    TextButton(onClick = { confirmReset = true }) {
                        Text("Reset to automatic categories", color = colors.textSecondary)
                    }
                }
            }
        }
    }

    editingId?.let { id ->
        val category = categories.firstOrNull { it.id == id }
        // The category may have been deleted meanwhile; only "" means a new one.
        if (category != null || id.isEmpty()) {
            CategoryEditDialog(
                category = category,
                categories = categories,
                apps = apps,
                loadIcon = loadIcon,
                onSave = { name, members ->
                    if (category == null) editor.create(name, members) else editor.update(category.id, name, members)
                },
                onDelete = category?.let { { editor.delete(it.id) } },
                onDismiss = { editingId = null },
            )
        } else {
            LaunchedEffect(id) { editingId = null }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset categories?") },
            text = { Text("Your categories are replaced by the ones Drengr detects from each app.") },
            confirmButton = {
                TextButton(onClick = {
                    editor.resetToDetected()
                    confirmReset = false
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

/** Name and apps of one category. [category] null makes a new one. */
@Composable
fun CategoryEditDialog(
    category: AppCategory?,
    categories: List<AppCategory>,
    apps: List<AppInfo>,
    loadIcon: suspend (AppInfo) -> ImageBitmap?,
    onSave: (name: String, apps: Set<String>) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val colors = DrengrTheme.colors
    var name by rememberSaveable(category?.id) { mutableStateOf(category?.name.orEmpty()) }
    var query by rememberSaveable { mutableStateOf("") }
    // Keeps members this list doesn't show (hidden or uninstalled apps) when saving.
    var selected by remember(category?.id) { mutableStateOf(category?.apps.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Members first, then the rest; fixed while the dialog is open so rows don't jump when ticked.
    val ordered = remember(apps, category?.id) {
        val initial = category?.apps.orEmpty()
        apps.sortedBy { it.key !in initial }
    }
    val shown = remember(ordered, query) {
        if (query.isBlank()) {
            ordered
        } else {
            ordered.mapNotNull { app -> FuzzyMatcher.score(query, app.label, app.searchKeywords)?.let { it to app } }
                .sortedByDescending { it.first }
                .map { it.second }
        }
    }
    val nameTaken = normalizeCategoryName(name).isNotEmpty() &&
        !AppCategories.isValidName(categories, name, exceptId = category?.id)
    val canSave = AppCategories.isValidName(categories, name, exceptId = category?.id)
    val selectedCount = apps.count { it.key in selected }

    FullScreenDialog(
        title = if (category == null) "New category" else "Edit category",
        onDismiss = onDismiss,
        actions = {
            if (onDelete != null) {
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, "Delete category") }
            }
            TextButton(
                onClick = {
                    onSave(normalizeCategoryName(name), selected)
                    onDismiss()
                },
                enabled = canSave,
            ) { Text("Save", color = if (canSave) colors.accent else colors.textSecondary) }
        },
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= MAX_CATEGORY_NAME_LENGTH) name = it },
                label = { Text("Name") },
                singleLine = true,
                isError = nameTaken,
                supportingText = if (nameTaken) {
                    { Text("There's already a category with this name") }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (selectedCount == 1) "1 app selected" else "$selectedCount apps selected",
                style = DrengrTheme.typography.caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )
            DrengrSearchField(value = query, onValueChange = { query = it }, placeholder = "Search apps")
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            items(shown, key = { it.key }) { app ->
                val checked = app.key in selected
                AppCheckRow(app, checked, loadIcon) {
                    selected = if (checked) selected - app.key else selected + app.key
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        if (query.isBlank()) "No apps." else "No apps match “$query”.",
                        style = DrengrTheme.typography.body,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete “${category?.name}”?") },
            text = { Text("The apps stay installed; only the category goes.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    confirmDelete = false
                    onDismiss()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

/** Ticks the categories one app is in; changes apply at once. Also creates a category holding it. */
@Composable
fun AppCategoriesDialog(
    app: AppInfo,
    categories: List<AppCategory>,
    onSetMember: (categoryId: String, member: Boolean) -> Unit,
    onCreate: (name: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by rememberSaveable(app.key) { mutableStateOf("") }
    val canCreate = AppCategories.isValidName(categories, newName)
    val create = {
        if (canCreate) {
            onCreate(normalizeCategoryName(newName))
            newName = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Categories") },
        text = {
            Column {
                Text(
                    app.label,
                    style = DrengrTheme.typography.caption,
                    color = DrengrTheme.colors.textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(categories, key = { it.id }) { category ->
                        val checked = app.key in category.apps
                        CheckRow(checked, onToggle = { onSetMember(category.id, !checked) }) {
                            Text(category.name, style = DrengrTheme.typography.body, modifier = Modifier.weight(1f))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { if (it.length <= MAX_CATEGORY_NAME_LENGTH) newName = it },
                        placeholder = { Text("New category") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { create() }),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = create, enabled = canCreate) {
                        Icon(Icons.Outlined.Add, "Create category with ${app.label}")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun AppCheckRow(app: AppInfo, checked: Boolean, loadIcon: suspend (AppInfo) -> ImageBitmap?, onToggle: () -> Unit) {
    CheckRow(checked, onToggle) {
        var icon by remember(app.key) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(app.key) { icon = loadIcon(app) }
        Box(Modifier.size(36.dp)) {
            icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            app.label,
            style = DrengrTheme.typography.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CheckRow(checked: Boolean, onToggle: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val colors = DrengrTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(DrengrTheme.shapes.small)
            .clickable(onClick = onToggle)
            .padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = colors.accent,
                checkmarkColor = colors.onAccent,
                uncheckedColor = colors.textSecondary,
            ),
        )
    }
}

@Composable
private fun FullScreenDialog(
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DrengrTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .systemBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(Modifier.widthIn(max = LocalLauncherLayout.current.readableMaxWidth).fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
                    Spacer(Modifier.width(4.dp))
                    Text(title, style = DrengrTheme.typography.title, modifier = Modifier.weight(1f))
                    actions()
                }
                content()
            }
        }
    }
}
