package com.apex.launcher.ui.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import com.apex.launcher.model.TabAlignment
import com.apex.launcher.model.WorkProfileLayout
import com.apex.launcher.ui.theme.ApexColors

/**
 * Condensed, scannable 4-card Settings UI:
 * 1. Appearance & Icons
 * 2. App Drawer & Categories (exclusive home for Drawer Layout switching)
 * 3. Gestures & System
 * 4. Updates & About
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF50B1120))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = ApexColors.TextPrimary,
                )
            }
            Text(
                text = "Settings",
                color = ApexColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Card 1: Appearance & Icons
            CompactSettingsCard("Appearance & Icons") {
                val packOptions = remember(installedIconPacks) {
                    listOf(IconPackInfo("", "System Default (Stock)")) + installedIconPacks
                }
                val selectedPack = packOptions.firstOrNull { it.packageName == settings.selectedIconPack } ?: packOptions.first()
                CompactDropdownRow(
                    title = "Icon Pack",
                    subtitle = selectedPack.label,
                    selected = selectedPack,
                    options = packOptions,
                    labelOf = { it.label },
                    onSelect = { onIconPackChanged(it.packageName) },
                )
                // Icon Size slider (75%..135%, 5% steps, default 115%)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Icon Size: ${settings.iconScalePercent}%", color = ApexColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = "Reset",
                        color = ApexColors.Accent,
                        fontSize = 11.5.sp,
                        modifier = Modifier.clickable { onUpdateSettings(settings.copy(iconScalePercent = 115)) },
                    )
                }
                androidx.compose.material3.Slider(
                    value = settings.iconScalePercent.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(iconScalePercent = ((it / 5f).toInt() * 5).coerceIn(75, 135))) },
                    valueRange = 75f..135f,
                    steps = 11,
                )
                CompactToggleRow(
                    title = "Two-Line Labels",
                    checked = settings.twoLineLabels,
                    onCheckedChange = { onUpdateSettings(settings.copy(twoLineLabels = it)) },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Label Size: ${settings.labelSizeSp}sp", color = ApexColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                androidx.compose.material3.Slider(
                    value = settings.labelSizeSp.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(labelSizeSp = it.toInt().coerceIn(10, 16))) },
                    valueRange = 10f..16f,
                    steps = 5,
                )
                SegmentedPill(
                    options = LabelColorMode.entries.map { it to it.label },
                    selected = settings.labelColorMode,
                    onSelect = { onUpdateSettings(settings.copy(labelColorMode = it)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (settings.labelColorMode == LabelColorMode.CUSTOM) {
                    val swatches = listOf(0xFFF8FAFC, 0xFF38BDF8, 0xFFA78BFA, 0xFF34D399, 0xFFFBBF24, 0xFFF87171, 0xFF1A1C1E)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        swatches.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(Color(argb.toULong()))
                                    .border(
                                        width = if (settings.customLabelColorArgb == argb) 2.5.dp else 1.dp,
                                        color = if (settings.customLabelColorArgb == argb) ApexColors.Accent else Color(0x44FFFFFF),
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                    )
                                    .clickable { onUpdateSettings(settings.copy(customLabelColorArgb = argb)) },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                        onClick = onOpenWallpaperPicker,
                        modifier = Modifier.weight(1f).height(36.dp),
                    ) { Text("Wallpaper", fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = onResetClockBounds,
                        modifier = Modifier.weight(1f).height(36.dp),
                    ) { Text("Reset Clock", fontSize = 12.sp) }
                }
            }

            // Card 2: App Drawer & Categories
            CompactSettingsCard("App Drawer & Categories") {
                SegmentedPill(
                    options = DrawerLayoutMode.entries.map { it to it.label },
                    selected = settings.drawerLayoutMode,
                    onSelect = { onUpdateSettings(settings.copy(drawerLayoutMode = it, categoryOnboardingCompleted = true)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (settings.drawerLayoutMode == DrawerLayoutMode.CATEGORY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SegmentedPill(
                            options = listOf(2 to "2 cols", 3 to "3 cols"),
                            selected = settings.categoryGridColumns,
                            onSelect = { onUpdateSettings(settings.copy(categoryGridColumns = it)) },
                            modifier = Modifier.weight(1f),
                        )
                        SegmentedPill(
                            options = CategorySortOrder.entries.map { it to it.label },
                            selected = settings.categorySortOrder,
                            onSelect = { onUpdateSettings(settings.copy(categorySortOrder = it)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenCategoryManager)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Manage Categories", color = ApexColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            Text("Add, rename, reorder, or reset", color = ApexColors.TextSecondary, fontSize = 11.sp)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ApexColors.TextSecondary)
                    }
                }
                SegmentedPill(
                    options = TabAlignment.entries.map { it to it.label },
                    selected = settings.tabAlignment,
                    onSelect = { onUpdateSettings(settings.copy(tabAlignment = it)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                CompactToggleRow(
                    title = "Quick Keyboard",
                    checked = settings.quickKeyboard,
                    onCheckedChange = { onUpdateSettings(settings.copy(quickKeyboard = it)) },
                )
                CompactDropdownRow(
                    title = "Work Profile Layout",
                    subtitle = settings.workProfileLayout.label,
                    selected = settings.workProfileLayout,
                    options = WorkProfileLayout.entries,
                    labelOf = { it.label },
                    onSelect = { onUpdateSettings(settings.copy(workProfileLayout = it)) },
                )
                // Compact Grid Dimension Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactDropdownRow(
                        title = "Home",
                        subtitle = "${settings.homeColumns}×${settings.homeRows}",
                        selected = settings.homeColumns,
                        options = listOf(4, 5, 6),
                        labelOf = { "$it cols" },
                        onSelect = { onUpdateSettings(settings.copy(homeColumns = it)) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SegmentedPill(
                        options = listOf(6, 7, 8, 9, 10).map { it to "${it}r" },
                        selected = settings.homeRows,
                        onSelect = { onUpdateSettings(settings.copy(homeRows = it)) },
                        modifier = Modifier.weight(1.3f),
                    )
                    SegmentedPill(
                        options = listOf(3, 4, 5, 6).map { it to "${it}d" },
                        selected = settings.dockColumns,
                        onSelect = { onUpdateSettings(settings.copy(dockColumns = it)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SegmentedPill(
                        options = listOf(4, 5, 6).map { it to "${it}dc" },
                        selected = settings.drawerColumns,
                        onSelect = { onUpdateSettings(settings.copy(drawerColumns = it)) },
                        modifier = Modifier.weight(1f),
                    )
                    SegmentedPill(
                        options = listOf(3, 4, 5, 6).map { it to "${it}fc" },
                        selected = settings.folderColumns,
                        onSelect = { onUpdateSettings(settings.copy(folderColumns = it)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Card 3: Gestures & System
            CompactSettingsCard("Gestures & System") {
                CompactToggleRow(
                    title = "Swipe down for notifications",
                    checked = settings.swipeDownNotificationsEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(swipeDownNotificationsEnabled = it)) },
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Double-Tap to Lock", color = ApexColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (isLockPermissionGranted) "Active" else "Tap to grant permission",
                            color = if (isLockPermissionGranted) ApexColors.Accent else ApexColors.TextSecondary,
                            fontSize = 11.sp,
                        )
                    }
                    if (!isLockPermissionGranted) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = onOpenLockAccessibility, modifier = Modifier.height(32.dp)) {
                                Text("Enable", fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = onRequestDeviceAdmin, modifier = Modifier.height(32.dp)) {
                                Text("Admin", fontSize = 11.sp)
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
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Default Launcher", color = ApexColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    if (isDefaultLauncher) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ApexColors.Accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Default", color = ApexColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = onRequestDefaultLauncher,
                            colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                            modifier = Modifier.height(32.dp),
                        ) {
                            Text("Set Default", color = Color(0xFF06202F), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Card 4: Updates & About
            CompactSettingsCard("Updates & About") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Apex Launcher v${BuildConfig.VERSION_NAME}",
                            color = ApexColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (updateStatusText.isNotBlank()) {
                            Text(
                                text = updateStatusText,
                                color = if (availableUpdate?.isNewer == true) ApexColors.Accent else ApexColors.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (availableUpdate != null && availableUpdate.isNewer && downloadProgress == null) {
                        Button(
                            onClick = { onInstallUpdate(availableUpdate) },
                            colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Text("Install", color = Color(0xFF06202F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onCheckForUpdates,
                            enabled = !isCheckingUpdate && downloadProgress == null,
                            modifier = Modifier.height(34.dp),
                        ) {
                            Text(if (isCheckingUpdate) "Checking…" else "Check Update", fontSize = 11.5.sp)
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
                CompactToggleRow(
                    title = "Auto-check",
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoCheckUpdates = it)) },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CompactSettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ApexColors.SurfaceCard)
            .border(1.dp, ApexColors.Hairline, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title.uppercase(),
            color = ApexColors.Accent,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        content()
    }
}

@Composable
private fun CompactToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = title, color = ApexColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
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
            .height(34.dp)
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
                    .height(30.dp)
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
    subtitle: String,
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
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, color = ApexColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = ApexColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x30FFFFFF))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = labelOf(selected), color = ApexColors.TextPrimary, fontSize = 12.sp, maxLines = 1)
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
