package com.drengr.launcher.feature.settings

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drengr.launcher.BuildConfig
import com.drengr.launcher.core.designsystem.AccentColor
import com.drengr.launcher.core.designsystem.Pill
import com.drengr.launcher.core.designsystem.DrengrCard
import com.drengr.launcher.core.designsystem.DrengrSearchField
import com.drengr.launcher.core.designsystem.DrengrTheme
import com.drengr.launcher.core.designsystem.LocalLauncherLayout
import com.drengr.launcher.core.designsystem.SectionHeader
import com.drengr.launcher.core.domain.AppInfo
import com.drengr.launcher.core.domain.AppLayout
import com.drengr.launcher.core.domain.PageId
import com.drengr.launcher.core.domain.Place
import com.drengr.launcher.feature.applications.CategoryManagerDialog
import com.drengr.launcher.core.domain.UserSettings
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, settings: UserSettings, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = DrengrTheme.colors
    val isDefaultHome by viewModel.isDefaultHome.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val dockApps by viewModel.dockApps.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    var managingCategories by rememberSaveable { mutableStateOf(false) }
    val goveeConnected by viewModel.goveeConnected.collectAsStateWithLifecycle()
    val notificationAccess by viewModel.notificationAccess.collectAsStateWithLifecycle()
    val contactsGranted by viewModel.contactsGranted.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshDefaultHome()
        viewModel.refreshNotificationAccess()
        viewModel.refreshContactsAccess()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshDefaultHome()
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let(viewModel::export)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let(viewModel::import)
    }

    fun requestDefaultHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
    }

    // Wide windows keep a readable column in the middle; the margins still scroll the list.
    val layout = LocalLauncherLayout.current
    val side = if (layout.isWide) {
        maxOf(20.dp, (layout.widthDp.dp - layout.readableMaxWidth) / 2)
    } else {
        20.dp
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
    ) {
        Row(Modifier.padding(horizontal = side - 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
            Text("Settings", style = DrengrTheme.typography.headline)
        }
        LazyColumn(
            // Edge-to-edge windows aren't resized for the keyboard; shrink the list ourselves.
            modifier = Modifier.imePadding(),
            contentPadding = PaddingValues(horizontal = side, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DrengrCard(Modifier.fillMaxWidth(), onClick = ::requestDefaultHome) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Default Home app", style = DrengrTheme.typography.title)
                            Text(
                                if (isDefaultHome) "Drengr is your Home app" else "Tap to make Drengr your Home app",
                                style = DrengrTheme.typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                        Pill(if (isDefaultHome) "Active" else "Not set", highlighted = isDefaultHome)
                    }
                }
            }

            item { SectionHeader("Appearance", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth()) {
                    Text("Accent color", style = DrengrTheme.typography.body)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentColor.entries.forEach { accent ->
                            val selected = accent == settings.accent
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(accent.accent)
                                    .border(2.dp, if (selected) colors.textPrimary else colors.divider, CircleShape)
                                    .clickable(onClickLabel = accent.displayName) { viewModel.setAccent(accent) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(Icons.Outlined.Check, null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    SettingRow("App drawer layout") {
                        Segmented(
                            options = AppLayout.entries.map { it.name },
                            selected = settings.appLayout.name,
                            onSelect = { name -> viewModel.setLayout(AppLayout.valueOf(name)) },
                        )
                    }
                    if (settings.appLayout == AppLayout.Grid) {
                        SettingRow("Grid columns") {
                            Segmented(
                                options = listOf("3", "4", "5", "6"),
                                selected = settings.gridColumns.toString(),
                                onSelect = { viewModel.setColumns(it.toInt()) },
                            )
                        }
                    }
                    SettingRow("Clock format") {
                        Segmented(
                            options = listOf("System", "12h", "24h"),
                            selected = when (settings.use24Hour) {
                                null -> "System"
                                true -> "24h"
                                false -> "12h"
                            },
                            onSelect = {
                                viewModel.setUse24Hour(
                                    when (it) {
                                        "24h" -> true
                                        "12h" -> false
                                        else -> null
                                    },
                                )
                            },
                        )
                    }
                }
            }

            item {
                WallpaperCard(
                    dim = settings.wallpaperDim,
                    onDimChange = viewModel::setWallpaperDim,
                    onChangeWallpaper = viewModel::changeWallpaper,
                )
            }

            item { SectionHeader("Weather", Modifier.padding(top = 8.dp)) }
            item { WeatherSettings(viewModel, settings) }

            item { SectionHeader("Dock", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 12.dp)) {
                    Text(
                        if (dockApps.isEmpty()) {
                            "No apps in the dock. Long-press any app and choose Add to dock."
                        } else {
                            "Top to bottom is left to right. Add apps by long-pressing them: phones show ${UserSettings.PHONE_DOCK_APPS}, tablets ${UserSettings.MAX_DOCK_APPS}."
                        },
                        style = DrengrTheme.typography.caption,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 4.dp),
                    )
                    dockApps.forEachIndexed { index, app ->
                        DockAppRow(
                            app = app,
                            loadIcon = viewModel::appIcon,
                            canMoveUp = index > 0,
                            canMoveDown = index < dockApps.lastIndex,
                            onMove = { viewModel.moveDockApp(app, it) },
                            onRemove = { viewModel.removeDockApp(app) },
                        )
                    }
                }
            }

            item { SectionHeader("Pages", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 12.dp)) {
                    settings.pageOrder.forEachIndexed { index, page ->
                        PageRow(
                            page = page,
                            visible = page == PageId.Home || page !in settings.hiddenPages,
                            canMoveUp = index > 0,
                            canMoveDown = index < settings.pageOrder.lastIndex,
                            onMove = { viewModel.movePage(page, it) },
                            onVisibleChange = { viewModel.setPageHidden(page, !it) },
                        )
                    }
                }
            }

            item { SectionHeader("Gestures", Modifier.padding(top = 8.dp)) }
            item {
                val choices = remember { viewModel.gestureChoices() }
                GestureSettingsCard(
                    settings = settings,
                    choices = choices,
                    onSetGesture = viewModel::setGesture,
                    onSetEdgeGuard = viewModel::setGestureEdgeGuard,
                )
            }

            item { SectionHeader("Command Center", Modifier.padding(top = 8.dp)) }
            item {
                CommandCenterSettingsCard(
                    settings = settings,
                    contactsGranted = contactsGranted,
                    onSearchNotes = viewModel::setSearchNotesAndTasks,
                    onSearchContacts = viewModel::setSearchContacts,
                    onContactsResult = viewModel::onContactsResult,
                    onClearRecents = viewModel::clearRecents,
                )
            }

            item { SectionHeader("Notifications & media", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    ClickRow(
                        title = if (notificationAccess) "Notification access: on" else "Allow notification access",
                        subtitle = if (notificationAccess) {
                            "Drengr counts notifications per app and reads what's playing. Tap to change."
                        } else {
                            "Needed for notification dots and track info on the Media page. Notification content is never stored."
                        },
                        onClick = viewModel::openNotificationAccess,
                    )
                    SwitchRow(
                        title = "Notification dots",
                        subtitle = if (notificationAccess) "A dot on apps with notifications" else "Works once notification access is on",
                        checked = settings.notificationDots,
                        onChange = viewModel::setNotificationDots,
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            item { SectionHeader("Smart home", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    if (goveeConnected) {
                        ClickRow(
                            title = "Disconnect Govee",
                            subtitle = "Connected. Removes your API key from this phone.",
                            onClick = viewModel::disconnectGovee,
                        )
                    } else {
                        Text(
                            "Govee isn't connected. Open the Smart home page to add your API key.",
                            style = DrengrTheme.typography.caption,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }

            item { SectionHeader("App categories", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    ClickRow(
                        "Manage categories",
                        when {
                            categories.isEmpty() -> "No categories. Add your own to filter the app list."
                            settings.appCategories == null -> "Detected automatically · tap to customize"
                            else -> categories.joinToString(", ") { it.name }
                        },
                    ) { managingCategories = true }
                }
            }

            item { SectionHeader("Hidden apps", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    if (hiddenApps.isEmpty()) {
                        Text(
                            "None. Long-press an app and choose Hide to keep it out of your app list.",
                            style = DrengrTheme.typography.caption,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    } else {
                        Text(
                            "Hidden apps still show up when you search in Command Center.",
                            style = DrengrTheme.typography.caption,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                        hiddenApps.forEach { app ->
                            HiddenAppRow(app, loadIcon = viewModel::appIcon, onUnhide = { viewModel.unhideApp(app) })
                        }
                    }
                }
            }

            item { SectionHeader("Backup & restore", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    ClickRow("Export settings", "Save a JSON file with your layout and preferences") {
                        exportLauncher.launch("drengr-settings-${LocalDate.now()}.json")
                    }
                    ClickRow("Import settings", "Restore from a Drengr JSON file") {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                }
            }

            item { SectionHeader("About", Modifier.padding(top = 8.dp)) }
            item {
                DrengrCard(Modifier.fillMaxWidth()) {
                    Text("DRENGR", style = DrengrTheme.typography.title, color = colors.accent)
                    Text("A smarter home for Android.", style = DrengrTheme.typography.body)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Version ${BuildConfig.VERSION_NAME}",
                        style = DrengrTheme.typography.mono,
                        color = colors.textSecondary,
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (managingCategories) {
        val apps by viewModel.visibleApps.collectAsStateWithLifecycle()
        CategoryManagerDialog(
            categories = categories,
            customized = settings.appCategories != null,
            apps = apps,
            editor = viewModel.categoryEditor,
            loadIcon = viewModel::appIcon,
            onDismiss = { managingCategories = false },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeatherSettings(viewModel: SettingsViewModel, settings: UserSettings) {
    val colors = DrengrTheme.colors
    val query by viewModel.placeQuery.collectAsStateWithLifecycle()
    val search by viewModel.placeResults.collectAsStateWithLifecycle()
    // Results appear below the search field, usually under the keyboard: scroll them into view.
    val resultsView = remember { BringIntoViewRequester() }
    LaunchedEffect(search) {
        if (search != PlaceSearch.Idle) resultsView.bringIntoView()
    }
    DrengrCard(Modifier.fillMaxWidth()) {
        SwitchRow(
            title = "Show weather on Home",
            subtitle = "Forecast from Open-Meteo (free, no account). Only a rounded location is sent.",
            checked = settings.weatherEnabled,
            onChange = viewModel::setWeatherEnabled,
        )
        if (!settings.weatherEnabled) return@DrengrCard

        Spacer(Modifier.height(12.dp))
        SettingRow("Units") {
            Segmented(
                options = listOf("System", "°C", "°F"),
                selected = when (settings.useFahrenheit) {
                    null -> "System"
                    true -> "°F"
                    false -> "°C"
                },
                onSelect = {
                    viewModel.setUseFahrenheit(
                        when (it) {
                            "°F" -> true
                            "°C" -> false
                            else -> null
                        },
                    )
                },
            )
        }

        Spacer(Modifier.height(8.dp))
        Text("Location", style = DrengrTheme.typography.body)
        Spacer(Modifier.height(4.dp))
        ChoiceRow(
            title = "Current location (approximate)",
            subtitle = "Asks for approximate location the first time",
            selected = settings.weatherPlace == null,
            onClick = { viewModel.setWeatherPlace(null) },
        )
        settings.weatherPlace?.let { place ->
            ChoiceRow(title = place.name, subtitle = "Chosen city", selected = true, onClick = {})
        }
        Spacer(Modifier.height(8.dp))
        DrengrSearchField(
            value = query,
            onValueChange = { viewModel.placeQuery.value = it },
            placeholder = if (settings.weatherPlace == null) "Or search for a city…" else "Search for another city…",
        )
        Column(Modifier.bringIntoViewRequester(resultsView)) { PlaceResults(search, query, viewModel::setWeatherPlace) }
    }
}

@Composable
private fun PlaceResults(search: PlaceSearch, query: String, onPick: (Place) -> Unit) {
    val colors = DrengrTheme.colors
    when (val result = search) {
        PlaceSearch.Idle -> Unit
        PlaceSearch.Failed -> Text(
            "Couldn't search. Check your connection.",
            style = DrengrTheme.typography.caption,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 8.dp),
        )
        is PlaceSearch.Results -> {
            if (result.places.isEmpty() && query.isNotBlank()) {
                Text(
                    "No matching places",
                    style = DrengrTheme.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (query.isNotBlank()) {
                result.places.forEach { place ->
                    ClickRow(place.name, "%.2f, %.2f".format(place.latitude, place.longitude)) {
                        onPick(place)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChoiceRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(DrengrTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = DrengrTheme.colors.accent,
                unselectedColor = DrengrTheme.colors.textSecondary,
            ),
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = DrengrTheme.typography.body)
            Text(subtitle, style = DrengrTheme.typography.caption, color = DrengrTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun WallpaperCard(dim: Int, onDimChange: (Int) -> Unit, onChangeWallpaper: () -> Unit) {
    val colors = DrengrTheme.colors
    // Track the drag locally and save once the finger lifts, instead of on every frame.
    var dragValue by remember(dim) { mutableFloatStateOf(dim.toFloat()) }
    DrengrCard(Modifier.fillMaxWidth()) {
        ClickRow("Change wallpaper", "Opens the system wallpaper picker", onChangeWallpaper)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Wallpaper dimming", style = DrengrTheme.typography.body, modifier = Modifier.weight(1f))
            Text("${dragValue.roundToInt()}%", style = DrengrTheme.typography.mono, color = colors.textSecondary)
        }
        Slider(
            value = dragValue,
            onValueChange = { dragValue = it },
            onValueChangeFinished = { onDimChange(dragValue.roundToInt()) },
            valueRange = 0f..100f,
            steps = 9,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surfaceElevated,
                activeTickColor = colors.onAccent,
                inactiveTickColor = colors.divider,
            ),
        )
        Text(
            "Darkens the wallpaper so text stays readable. 100% hides it.",
            style = DrengrTheme.typography.caption,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun SettingRow(title: String, control: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = DrengrTheme.typography.body, modifier = Modifier.weight(1f))
        control()
    }
}

@Composable
private fun Segmented(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val colors = DrengrTheme.colors
    val shape = DrengrTheme.shapes.small
    Row(
        Modifier
            .clip(shape)
            .border(1.dp, colors.divider, shape),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Text(
                option,
                style = DrengrTheme.typography.caption,
                color = if (isSelected) colors.onAccent else colors.textSecondary,
                modifier = Modifier
                    .background(if (isSelected) colors.accent else colors.surface)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun PageRow(
    page: PageId,
    visible: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onVisibleChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(start = 4.dp)) {
            Text(page.title, style = DrengrTheme.typography.body)
            if (page == PageId.Home) {
                Text("Always shown", style = DrengrTheme.typography.caption, color = DrengrTheme.colors.textSecondary)
            }
        }
        IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
            Icon(Icons.Outlined.KeyboardArrowUp, "Move ${page.title} up")
        }
        IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
            Icon(Icons.Outlined.KeyboardArrowDown, "Move ${page.title} down")
        }
        Switch(
            checked = visible,
            onCheckedChange = onVisibleChange,
            enabled = page != PageId.Home,
            colors = drengrSwitchColors(),
        )
    }
}

@Composable
internal fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = DrengrTheme.typography.body)
            Text(subtitle, style = DrengrTheme.typography.caption, color = DrengrTheme.colors.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange, colors = drengrSwitchColors())
    }
}

@Composable
private fun DockAppRow(
    app: AppInfo,
    loadIcon: suspend (AppInfo) -> ImageBitmap?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        SettingsAppIcon(app, loadIcon)
        Spacer(Modifier.width(12.dp))
        Text(app.label, style = DrengrTheme.typography.body, maxLines = 1, modifier = Modifier.weight(1f))
        IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
            Icon(Icons.Outlined.KeyboardArrowUp, "Move ${app.label} left")
        }
        IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
            Icon(Icons.Outlined.KeyboardArrowDown, "Move ${app.label} right")
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Outlined.Close, "Remove ${app.label} from dock", tint = DrengrTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun SettingsAppIcon(app: AppInfo, loadIcon: suspend (AppInfo) -> ImageBitmap?) {
    var icon by remember(app.key) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(app.key) { icon = loadIcon(app) }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = Modifier.size(36.dp))
    } else {
        Spacer(Modifier.size(36.dp))
    }
}

@Composable
private fun HiddenAppRow(app: AppInfo, loadIcon: suspend (AppInfo) -> ImageBitmap?, onUnhide: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        SettingsAppIcon(app, loadIcon)
        Spacer(Modifier.width(12.dp))
        Text(app.label, style = DrengrTheme.typography.body, modifier = Modifier.weight(1f))
        TextButton(onClick = onUnhide) { Text("Unhide", color = DrengrTheme.colors.accent) }
    }
}

@Composable
internal fun ClickRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(title, style = DrengrTheme.typography.body)
        Text(subtitle, style = DrengrTheme.typography.caption, color = DrengrTheme.colors.textSecondary)
    }
}

@Composable
private fun drengrSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = DrengrTheme.colors.onAccent,
    checkedTrackColor = DrengrTheme.colors.accent,
    uncheckedThumbColor = DrengrTheme.colors.textSecondary,
    uncheckedTrackColor = DrengrTheme.colors.surfaceElevated,
    uncheckedBorderColor = DrengrTheme.colors.divider,
)
