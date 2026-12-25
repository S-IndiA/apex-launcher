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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apex.launcher.BuildConfig
import com.apex.launcher.data.UpdateInfo
import com.apex.launcher.model.CategorySortOrder
import com.apex.launcher.model.ClockStyle
import com.apex.launcher.model.DrawerLayoutMode
import com.apex.launcher.model.GridBounds
import com.apex.launcher.model.IconPackInfo
import com.apex.launcher.model.LauncherSettings
import com.apex.launcher.model.TabAlignment
import com.apex.launcher.model.WorkProfileLayout
import com.apex.launcher.ui.theme.ApexColors

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    installedIconPacks: List<IconPackInfo>,
    isDefaultLauncher: Boolean,
    isLockPermissionGranted: Boolean,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onIconPackChanged: (String) -> Unit,
    onCircularMaskChanged: (Boolean) -> Unit,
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
            .background(Color(0xF00B1120))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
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
                text = "Apex Launcher Settings",
                color = ApexColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Home Screen & Appearance
            SettingsSection("Home Screen & Appearance") {
                val packOptions = remember(installedIconPacks) {
                    listOf(IconPackInfo("", "System Default (Stock)")) + installedIconPacks
                }
                val selectedPack = packOptions.firstOrNull { it.packageName == settings.selectedIconPack } ?: packOptions.first()
                EnumDropdownRow(
                    title = "Icon Pack",
                    subtitle = if (installedIconPacks.isEmpty()) "No third-party icon packs installed" else "${installedIconPacks.size} pack(s) detected",
                    selected = selectedPack,
                    options = packOptions,
                    labelOf = { it.label },
                    onSelect = { onIconPackChanged(it.packageName) },
                )
                ToggleRow(
                    title = "Circular Icon Mask",
                    subtitle = "Apply uniform circular masks across all icons",
                    checked = settings.circularIconMask,
                    onCheckedChange = onCircularMaskChanged,
                )
                ToggleRow(
                    title = "Show app labels on Home",
                    subtitle = "Display titles below icons on the 5×8 workspace",
                    checked = settings.showAppLabelsOnHome,
                    onCheckedChange = { onUpdateSettings(settings.copy(showAppLabelsOnHome = it)) },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenWallpaperPicker,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Wallpaper")
                    }
                    OutlinedButton(
                        onClick = onResetClockBounds,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Reset Clock")
                    }
                }
            }

            // App Drawer
            SettingsSection("App Drawer") {
                EnumDropdownRow(
                    title = "Layout Mode",
                    subtitle = "Windows-style Category View is active by default",
                    selected = settings.drawerLayoutMode,
                    options = DrawerLayoutMode.entries,
                    labelOf = { it.label },
                    onSelect = { onUpdateSettings(settings.copy(drawerLayoutMode = it)) },
                )
                EnumDropdownRow(
                    title = "Category Grid Columns",
                    subtitle = "Number of category folder cards side-by-side",
                    selected = settings.categoryGridColumns,
                    options = listOf(2, 3),
                    labelOf = { "$it Side-by-Side" },
                    onSelect = { onUpdateSettings(settings.copy(categoryGridColumns = it)) },
                )
                EnumDropdownRow(
                    title = "Category Folder Order",
                    subtitle = "Sort alphabetically or reorder manually",
                    selected = settings.categorySortOrder,
                    options = CategorySortOrder.entries,
                    labelOf = { it.label },
                    onSelect = { onUpdateSettings(settings.copy(categorySortOrder = it)) },
                )
                OutlinedButton(
                    onClick = onOpenCategoryManager,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Customize Categories")
                }
                EnumDropdownRow(
                    title = "Tab Alignment",
                    subtitle = "Top/Bottom bars or Left/Right vertical rails",
                    selected = settings.tabAlignment,
                    options = TabAlignment.entries,
                    labelOf = { it.label },
                    onSelect = { onUpdateSettings(settings.copy(tabAlignment = it)) },
                )
                ToggleRow(
                    title = "Quick Keyboard",
                    subtitle = "Focus search and open keyboard when drawer opens",
                    checked = settings.quickKeyboard,
                    onCheckedChange = { onUpdateSettings(settings.copy(quickKeyboard = it)) },
                )
                EnumDropdownRow(
                    title = "Work Profile Layout",
                    subtitle = "How managed work apps appear in the drawer",
                    selected = settings.workProfileLayout,
                    options = WorkProfileLayout.entries,
                    labelOf = { it.label },
                    onSelect = { onUpdateSettings(settings.copy(workProfileLayout = it)) },
                )
            }

            // Gestures
            SettingsSection("Gestures") {
                ToggleRow(
                    title = "Swipe down for notifications",
                    subtitle = "Pull down anywhere on Home to expand shade",
                    checked = settings.swipeDownNotificationsEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(swipeDownNotificationsEnabled = it)) },
                )
                ToggleRow(
                    title = "Double-tap to lock",
                    subtitle = if (isLockPermissionGranted) "Ready (permission active)" else "Requires Accessibility or Device Admin",
                    checked = settings.doubleTapToLockEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(doubleTapToLockEnabled = it)) },
                )
                if (!isLockPermissionGranted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onOpenLockAccessibility,
                            colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                            Text("Accessibility", color = Color(0xFF06202F))
                        }
                        OutlinedButton(
                            onClick = onRequestDeviceAdmin,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Device Admin")
                        }
                    }
                }
            }

            // Clock Style
            SettingsSection("Clock Style") {
                EnumDropdownRow(
                    title = "Clock typography",
                    subtitle = "Current footprint: ${settings.clockBounds.colSpan}×${settings.clockBounds.rowSpan}",
                    selected = settings.clockStyle,
                    options = ClockStyle.entries,
                    labelOf = { it.label },
                    onSelect = { onUpdateSettings(settings.copy(clockStyle = it)) },
                )
                ToggleRow(
                    title = "24-hour format",
                    subtitle = "Display hours from 00 to 23",
                    checked = settings.use24HourClock,
                    onCheckedChange = { onUpdateSettings(settings.copy(use24HourClock = it)) },
                )
            }

            // Updates
            SettingsSection("Updates") {
                Text(
                    text = "Current version: ${BuildConfig.VERSION_NAME}",
                    color = ApexColors.TextSecondary,
                    fontSize = 12.5.sp,
                )
                if (updateStatusText.isNotBlank()) {
                    Text(
                        text = updateStatusText,
                        color = if (availableUpdate?.isNewer == true) ApexColors.Accent else ApexColors.TextSecondary,
                        fontSize = 12.5.sp,
                    )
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
                    subtitle = "Checks GitHub Releases at most once every 12 hours",
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoCheckUpdates = it)) },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onCheckForUpdates,
                        enabled = !isCheckingUpdate && downloadProgress == null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text(if (isCheckingUpdate) "Checking…" else "Check for Updates")
                    }
                    if (availableUpdate != null && availableUpdate.isNewer && downloadProgress == null) {
                        Button(
                            onClick = { onInstallUpdate(availableUpdate) },
                            colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Install v${availableUpdate.versionName}", color = Color(0xFF06202F), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // About / Set as Default Launcher
            SettingsSection("About / Default Launcher") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Apex Launcher",
                            color = ApexColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                            color = ApexColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    if (isDefaultLauncher) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ApexColors.Accent,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Default", color = ApexColors.Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (!isDefaultLauncher) {
                    Button(
                        onClick = onRequestDefaultLauncher,
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = Color(0xFF06202F), modifier = Modifier.padding(end = 6.dp))
                        Text("Set as Default Launcher", color = Color(0xFF06202F), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ApexColors.SurfaceCard)
            .border(1.dp, ApexColors.Hairline, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title.uppercase(),
            color = ApexColors.Accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = ApexColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = ApexColors.TextSecondary, fontSize = 12.sp)
        }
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
private fun <T> EnumDropdownRow(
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
            .clickable { expanded = true }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = ApexColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = ApexColors.TextSecondary, fontSize = 12.sp)
        }
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x33FFFFFF))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = labelOf(selected),
                    color = ApexColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = ApexColors.TextPrimary,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(labelOf(opt)) },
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
