package com.apex.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apex.launcher.BuildConfig
import com.apex.launcher.data.UpdateInfo
import com.apex.launcher.model.CategorySortOrder
import com.apex.launcher.model.ClockContrastMode
import com.apex.launcher.model.DrawerLayoutMode
import com.apex.launcher.model.IconPackInfo
import com.apex.launcher.model.LabelColorMode
import com.apex.launcher.model.LauncherSettings
import com.apex.launcher.model.SurfaceAppearanceConfig
import com.apex.launcher.model.TabAlignment
import com.apex.launcher.model.WorkProfileLayout
import com.apex.launcher.ui.theme.ApexColors

private enum class SettingsPage(val title: String) {
    HUB("Settings"),
    HOME("Home"),
    DRAWER("Drawer"),
    DOCK("Dock"),
    FOLDER("Folder"),
    OTHERS("Others"),
}

/**
 * Ultra-clean Main Settings Hub with ONLY 5 navigation rows:
 * Home, Drawer, Dock, Folder, Others.
 * Each opens its own dedicated sub-settings screen with independent per-surface
 * icon & label customization.
 */
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    installedIconPacks: List<IconPackInfo>,
    isDefaultLauncher: Boolean,
    isLockPermissionGranted: Boolean,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onIconPackChanged: (String) -> Unit,
    onOpenCategoryManager: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenLockAccessibility: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onResetClockBounds: () -> Unit,
    updateStatusText: String = "",
    availableUpdate: UpdateInfo? = null,
    isCheckingUpdate: Boolean = false,
    downloadProgress: Float? = null,
    onCheckForUpdates: () -> Unit = {},
    onInstallUpdate: (UpdateInfo) -> Unit = {},
    onBack: () -> Unit,
) {
    var activePage by remember { mutableStateOf(SettingsPage.HUB) }

    BackHandler(enabled = activePage != SettingsPage.HUB) {
        activePage = SettingsPage.HUB
    }

    val activePackLabel = remember(settings.selectedIconPack, installedIconPacks) {
        if (settings.selectedIconPack.isBlank()) "System Default Icons"
        else installedIconPacks.firstOrNull { it.packageName == settings.selectedIconPack }?.label ?: settings.selectedIconPack
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF60B1120))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal TopAppBar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                if (activePage == SettingsPage.HUB) onBack() else activePage = SettingsPage.HUB
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = ApexColors.TextPrimary,
                )
            }
            Text(
                text = activePage.title,
                color = ApexColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activePage) {
                SettingsPage.HUB -> {
                    HubRow(
                        icon = Icons.Rounded.Home,
                        title = "Home",
                        subtitle = "${settings.homeColumns}×${settings.homeRows} Grid • ${settings.homeAppearance.iconScalePercent}% Icons",
                        onClick = { activePage = SettingsPage.HOME },
                    )
                    HubRow(
                        icon = Icons.Rounded.Apps,
                        title = "Drawer",
                        subtitle = "${settings.drawerLayoutMode.label} • ${settings.categoryGridColumns} Cols • ${settings.drawerAppearance.iconScalePercent}% Icons",
                        onClick = { activePage = SettingsPage.DRAWER },
                    )
                    HubRow(
                        icon = Icons.Rounded.Dock,
                        title = "Dock",
                        subtitle = "${settings.dockColumns} Icons • ${settings.dockAppearance.iconScalePercent}% Icons",
                        onClick = { activePage = SettingsPage.DOCK },
                    )
                    HubRow(
                        icon = Icons.Rounded.Folder,
                        title = "Folder",
                        subtitle = "${settings.folderColumns} Cols • ${settings.categorySortOrder.label} • ${settings.folderAppearance.iconScalePercent}% Icons",
                        onClick = { activePage = SettingsPage.FOLDER },
                    )
                    HubRow(
                        icon = Icons.Rounded.MoreHoriz,
                        title = "Others",
                        subtitle = "$activePackLabel • v${BuildConfig.VERSION_NAME}",
                        onClick = { activePage = SettingsPage.OTHERS },
                    )
                }

                SettingsPage.HOME -> {
                    SectionCard("Grid Size") {
                        CompactDropdownRow(
                            title = "Columns",
                            selected = settings.homeColumns,
                            options = listOf(4, 5, 6),
                            labelOf = { "$it Columns" },
                            onSelect = { onUpdateSettings(settings.copy(homeColumns = it)) },
                        )
                        SegmentedPill(
                            options = listOf(6, 7, 8, 9, 10).map { it to "$it rows" },
                            selected = settings.homeRows,
                            onSelect = { onUpdateSettings(settings.copy(homeRows = it)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SurfaceAppearanceSection(
                        title = "Home Icons & Labels",
                        config = settings.homeAppearance,
                        onChange = { onUpdateSettings(settings.copy(homeAppearance = it)) },
                    )
                    SectionCard("Clock Widget") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SegmentedPill(
                                options = listOf(false to "12h", true to "24h"),
                                selected = settings.use24HourClock,
                                onSelect = { onUpdateSettings(settings.copy(use24HourClock = it)) },
                                modifier = Modifier.weight(0.9f),
                            )
                            SegmentedPill(
                                options = ClockContrastMode.entries.map { it to it.label },
                                selected = settings.clockContrastMode,
                                onSelect = { onUpdateSettings(settings.copy(clockContrastMode = it)) },
                                modifier = Modifier.weight(1.3f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onResetClockBounds,
                                modifier = Modifier.weight(1f).height(38.dp),
                            ) { Text("Reset Clock", fontSize = 12.5.sp) }
                            OutlinedButton(
                                onClick = onOpenWallpaperPicker,
                                modifier = Modifier.weight(1f).height(38.dp),
                            ) { Text("Wallpaper", fontSize = 12.5.sp) }
                        }
                    }
                }

                SettingsPage.DRAWER -> {
                    SectionCard("Layout Mode") {
                        SegmentedPill(
                            options = DrawerLayoutMode.entries.map { it to it.label },
                            selected = settings.drawerLayoutMode,
                            onSelect = { onUpdateSettings(settings.copy(drawerLayoutMode = it, categoryOnboardingCompleted = true)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SectionCard("Grid Size") {
                        SegmentedPill(
                            options = listOf(2 to "2 Category Cols", 3 to "3 Category Cols"),
                            selected = settings.categoryGridColumns,
                            onSelect = { onUpdateSettings(settings.copy(categoryGridColumns = it)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SegmentedPill(
                            options = listOf(4, 5, 6).map { it to "$it Drawer Cols" },
                            selected = settings.drawerColumns,
                            onSelect = { onUpdateSettings(settings.copy(drawerColumns = it)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        CompactDropdownRow(
                            title = "Paged Rows",
                            selected = settings.drawerRows,
                            options = listOf(5, 6, 7, 8, 9, 10),
                            labelOf = { "$it Rows" },
                            onSelect = { onUpdateSettings(settings.copy(drawerRows = it)) },
                        )
                    }
                    SurfaceAppearanceSection(
                        title = "Drawer Icons & Labels",
                        config = settings.drawerAppearance,
                        onChange = { onUpdateSettings(settings.copy(drawerAppearance = it)) },
                    )
                    SectionCard("Navigation & Work Profile") {
                        SegmentedPill(
                            options = TabAlignment.entries.map { it to it.label },
                            selected = settings.tabAlignment,
                            onSelect = { onUpdateSettings(settings.copy(tabAlignment = it)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ToggleRow(
                            title = "Quick Keyboard",
                            checked = settings.quickKeyboard,
                            onCheckedChange = { onUpdateSettings(settings.copy(quickKeyboard = it)) },
                        )
                        CompactDropdownRow(
                            title = "Work Profile Layout",
                            selected = settings.workProfileLayout,
                            options = WorkProfileLayout.entries,
                            labelOf = { it.label },
                            onSelect = { onUpdateSettings(settings.copy(workProfileLayout = it)) },
                        )
                    }
                }

                SettingsPage.DOCK -> {
                    SectionCard("Dock Layout") {
                        SegmentedPill(
                            options = listOf(3, 4, 5, 6).map { it to "$it Icons" },
                            selected = settings.dockColumns,
                            onSelect = { onUpdateSettings(settings.copy(dockColumns = it)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SurfaceAppearanceSection(
                        title = "Dock Icons & Labels",
                        config = settings.dockAppearance,
                        onChange = { onUpdateSettings(settings.copy(dockAppearance = it)) },
                    )
                }

                SettingsPage.FOLDER -> {
                    SectionCard("Folder Layout") {
                        SegmentedPill(
                            options = listOf(3, 4, 5, 6).map { it to "$it Cols" },
                            selected = settings.folderColumns,
                            onSelect = { onUpdateSettings(settings.copy(folderColumns = it)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SegmentedPill(
                            options = CategorySortOrder.entries.map { it to it.label },
                            selected = settings.categorySortOrder,
                            onSelect = { onUpdateSettings(settings.copy(categorySortOrder = it)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SurfaceAppearanceSection(
                        title = "Folder Icons & Labels",
                        config = settings.folderAppearance,
                        onChange = { onUpdateSettings(settings.copy(folderAppearance = it)) },
                    )
                    SectionCard("Categories") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenCategoryManager)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Manage Categories", color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("Add, rename, reorder, or reset", color = ApexColors.TextSecondary, fontSize = 11.5.sp)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ApexColors.TextSecondary)
                        }
                    }
                }

                SettingsPage.OTHERS -> {
                    SectionCard("Icon Pack") {
                        val packOptions = remember(installedIconPacks) {
                            listOf(IconPackInfo("", "System Default (Stock)")) + installedIconPacks
                        }
                        val selectedPack = packOptions.firstOrNull { it.packageName == settings.selectedIconPack } ?: packOptions.first()
                        CompactDropdownRow(
                            title = "Active Pack",
                            selected = selectedPack,
                            options = packOptions,
                            labelOf = { it.label },
                            onSelect = { onIconPackChanged(it.packageName) },
                        )
                    }
                    SectionCard("Gestures & Permissions") {
                        ToggleRow(
                            title = "Swipe down for notifications",
                            checked = settings.swipeDownNotificationsEnabled,
                            onCheckedChange = { onUpdateSettings(settings.copy(swipeDownNotificationsEnabled = it)) },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Double-Tap to Lock", color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    if (isLockPermissionGranted) "Active" else "Permission needed",
                                    color = if (isLockPermissionGranted) ApexColors.Accent else ApexColors.TextSecondary,
                                    fontSize = 11.5.sp,
                                )
                            }
                            if (!isLockPermissionGranted) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = onOpenLockAccessibility, modifier = Modifier.height(34.dp)) {
                                        Text("Enable", fontSize = 11.5.sp)
                                    }
                                    OutlinedButton(onClick = onRequestDeviceAdmin, modifier = Modifier.height(34.dp)) {
                                        Text("Admin", fontSize = 11.5.sp)
                                    }
                                }
                            } else {
                                Switch(
                                    checked = settings.doubleTapToLockEnabled,
                                    onCheckedChange = { onUpdateSettings(settings.copy(doubleTapToLockEnabled = it)) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF06202F), checkedTrackColor = ApexColors.Accent),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Default Launcher", color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            if (isDefaultLauncher) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ApexColors.Accent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Default", color = ApexColors.Accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Button(
                                    onClick = onRequestDefaultLauncher,
                                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Text("Set Default", color = Color(0xFF06202F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    SectionCard("Updates & About") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Apex Launcher v${BuildConfig.VERSION_NAME}", color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                if (updateStatusText.isNotBlank()) {
                                    Text(
                                        text = updateStatusText,
                                        color = if (availableUpdate?.isNewer == true) ApexColors.Accent else ApexColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (availableUpdate != null && availableUpdate.isNewer && downloadProgress == null) {
                                Button(
                                    onClick = { onInstallUpdate(availableUpdate) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                                    modifier = Modifier.height(36.dp),
                                ) {
                                    Text("Install", color = Color(0xFF06202F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onCheckForUpdates,
                                    enabled = !isCheckingUpdate && downloadProgress == null,
                                    modifier = Modifier.height(36.dp),
                                ) {
                                    Text(if (isCheckingUpdate) "Checking…" else "Check Update", fontSize = 12.sp)
                                }
                            }
                        }
                        if (downloadProgress != null) {
                            LinearProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = ApexColors.Accent,
                            )
                        }
                        ToggleRow(
                            title = "Auto-Check on Launch",
                            checked = settings.autoCheckUpdates,
                            onCheckedChange = { onUpdateSettings(settings.copy(autoCheckUpdates = it)) },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ApexColors.SurfaceCard)
            .border(1.dp, ApexColors.Hairline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ApexColors.AccentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = ApexColors.Accent, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = ApexColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = ApexColors.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ApexColors.TextSecondary)
    }
}

@Composable
private fun SurfaceAppearanceSection(
    title: String,
    config: SurfaceAppearanceConfig,
    onChange: (SurfaceAppearanceConfig) -> Unit,
) {
    SectionCard(title) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Icon Size: ${config.iconScalePercent}%", color = ApexColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(
                text = "Reset",
                color = ApexColors.Accent,
                fontSize = 12.sp,
                modifier = Modifier.clickable { onChange(config.copy(iconScalePercent = 115)) },
            )
        }
        Slider(
            value = config.iconScalePercent.toFloat(),
            onValueChange = { onChange(config.copy(iconScalePercent = ((it / 5f).toInt() * 5).coerceIn(75, 135))) },
            valueRange = 75f..135f,
            steps = 11,
        )
        ToggleRow(
            title = "Show Labels",
            checked = config.showLabels,
            onCheckedChange = { onChange(config.copy(showLabels = it)) },
        )
        if (config.showLabels) {
            ToggleRow(
                title = "Two-Line Labels",
                checked = config.twoLineLabels,
                onCheckedChange = { onChange(config.copy(twoLineLabels = it)) },
            )
            Text("Label Size: ${config.labelSizeSp}sp", color = ApexColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Slider(
                value = config.labelSizeSp.toFloat(),
                onValueChange = { onChange(config.copy(labelSizeSp = it.toInt().coerceIn(10, 16))) },
                valueRange = 10f..16f,
                steps = 5,
            )
            SegmentedPill(
                options = LabelColorMode.entries.map { it to it.label },
                selected = config.labelColorMode,
                onSelect = { onChange(config.copy(labelColorMode = it)) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (config.labelColorMode == LabelColorMode.CUSTOM) {
                val swatches = listOf(0xFFF8FAFC, 0xFF38BDF8, 0xFFA78BFA, 0xFF34D399, 0xFFFBBF24, 0xFFF87171, 0xFF1A1C1E)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    swatches.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb.toULong()))
                                .border(
                                    width = if (config.customLabelColorArgb == argb) 2.5.dp else 1.dp,
                                    color = if (config.customLabelColorArgb == argb) ApexColors.Accent else Color(0x44FFFFFF),
                                    shape = CircleShape,
                                )
                                .clickable { onChange(config.copy(customLabelColorArgb = argb)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ApexColors.SurfaceCard)
            .border(1.dp, ApexColors.Hairline, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title.uppercase(),
            color = ApexColors.Accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF06202F),
                checkedTrackColor = ApexColors.Accent,
            ),
        )
    }
}

@Composable
private fun <T> SegmentedPill(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x28FFFFFF))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) ApexColors.Accent else Color.Transparent)
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (active) Color(0xFF06202F) else ApexColors.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun <T> CompactDropdownRow(
    title: String,
    selected: T,
    options: List<T>,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable { expanded = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, color = ApexColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x30FFFFFF))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(labelOf(selected), color = ApexColors.TextPrimary, fontSize = 12.sp, maxLines = 1)
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = ApexColors.TextPrimary, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(if (opt == selected) "✓ ${labelOf(opt)}" else labelOf(opt)) },
                        onClick = {
                            expanded = false
                            onSelect(opt)
                        },
                    )
                }
            }
        }
    }
}
