package com.apex.launcher.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apex.launcher.data.SmartCategoryEngine
import com.apex.launcher.model.AppInfo
import com.apex.launcher.model.DragPayload
import com.apex.launcher.model.DragSource
import com.apex.launcher.model.DrawerFolder
import com.apex.launcher.model.DrawerLayoutMode
import com.apex.launcher.model.GRID_COLUMNS
import com.apex.launcher.model.LauncherSettings
import com.apex.launcher.model.TabAlignment
import com.apex.launcher.model.WorkProfileLayout
import com.apex.launcher.ui.components.LabeledAppIcon
import com.apex.launcher.ui.components.LabeledFolderIcon
import com.apex.launcher.ui.theme.ApexColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawer(
    visible: Boolean,
    allApps: List<AppInfo>,
    allAppsByKey: Map<String, AppInfo>,
    drawerFolders: List<DrawerFolder>,
    settings: LauncherSettings,
    hasWorkProfile: Boolean,
    isWorkQuiet: Boolean,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (DrawerFolder) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
    onToggleWorkQuiet: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onKeepCategoryMode: () -> Unit,
    onSwitchDrawerMode: (DrawerLayoutMode) -> Unit,
    onClose: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Auto-focus search & raise keyboard when Quick Keyboard is enabled
    LaunchedEffect(visible, settings.quickKeyboard) {
        if (visible && settings.quickKeyboard) {
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        } else if (!visible) {
            searchQuery = ""
            keyboardController?.hide()
        }
    }

    val personalApps = remember(allApps, searchQuery) {
        allApps.filter { !it.isWorkProfile && matchesQuery(it, searchQuery) }
    }
    val workApps = remember(allApps, searchQuery) {
        allApps.filter { it.isWorkProfile && matchesQuery(it, searchQuery) }
    }

    val useProfileTabs = hasWorkProfile && settings.workProfileLayout == WorkProfileLayout.TABS
    val showCategoryBanner = !settings.categoryOnboardingCompleted && settings.drawerLayoutMode == DrawerLayoutMode.CATEGORY

    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = Personal, 1 = Work

    val tabBarContent: @Composable (Boolean) -> Unit = { isVertical ->
        DrawerControlStrip(
            isVertical = isVertical,
            searchQuery = searchQuery,
            onSearchChange = { searchQuery = it },
            focusRequester = focusRequester,
            showProfileTabs = useProfileTabs,
            selectedTabIndex = selectedTabIndex,
            onSelectTab = { selectedTabIndex = it },
            onOpenSettings = onOpenSettings,
            onClose = onClose,
        )
    }

    val mainBody: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            // Work Profile quick-access toggle header (when a Work Profile exists)
            if (hasWorkProfile) {
                WorkProfileHeader(
                    isQuiet = isWorkQuiet,
                    workCount = workApps.size,
                    onToggleQuiet = onToggleWorkQuiet,
                )
            }

            // First-Launch Setup Suggestion Banner recommending Smart Category Organization
            AnimatedVisibility(visible = showCategoryBanner) {
                CategorySuggestionCard(
                    onKeepCategory = onKeepCategoryMode,
                    onSwitchVertical = { onSwitchDrawerMode(DrawerLayoutMode.VERTICAL) },
                    onSwitchPaged = { onSwitchDrawerMode(DrawerLayoutMode.PAGED) },
                )
            }

            // Drawer Content Area
            val appsToShow: List<AppInfo> = when {
                useProfileTabs && selectedTabIndex == 1 -> workApps
                useProfileTabs && selectedTabIndex == 0 -> personalApps
                settings.workProfileLayout == WorkProfileLayout.START -> workApps + personalApps
                settings.workProfileLayout == WorkProfileLayout.END -> personalApps + workApps
                settings.workProfileLayout == WorkProfileLayout.FOLDER -> personalApps
                else -> (personalApps + workApps).sortedBy { it.label.lowercase() }
            }

            val virtualWorkFolder: DrawerFolder? =
                if (hasWorkProfile && settings.workProfileLayout == WorkProfileLayout.FOLDER && workApps.isNotEmpty()) {
                    DrawerFolder(id = "__work_profile_folder__", title = "Work", appKeys = workApps.map { it.componentKey })
                } else {
                    null
                }

            val effectiveFolders = remember(drawerFolders, virtualWorkFolder, useProfileTabs, selectedTabIndex) {
                val base = if (useProfileTabs && selectedTabIndex == 1) emptyList() else drawerFolders
                if (virtualWorkFolder != null) listOf(virtualWorkFolder) + base else base
            }

            val activeMode = if (searchQuery.isNotBlank()) DrawerLayoutMode.VERTICAL else settings.drawerLayoutMode

            when (activeMode) {
                DrawerLayoutMode.CATEGORY -> CategoryDrawerContent(
                    apps = appsToShow,
                    folders = effectiveFolders,
                    allAppsByKey = allAppsByKey,
                    getIcon = getIcon,
                    onAppClick = onAppClick,
                    onFolderClick = onFolderClick,
                    onStartDragOut = onStartDragOut,
                    onUpdateDrag = onUpdateDrag,
                    onEndDrag = onEndDrag,
                )
                DrawerLayoutMode.VERTICAL -> VerticalDrawerContent(
                    apps = appsToShow,
                    folders = effectiveFolders,
                    allAppsByKey = allAppsByKey,
                    getIcon = getIcon,
                    onAppClick = onAppClick,
                    onFolderClick = onFolderClick,
                    onStartDragOut = onStartDragOut,
                    onUpdateDrag = onUpdateDrag,
                    onEndDrag = onEndDrag,
                )
                DrawerLayoutMode.PAGED -> PagedDrawerContent(
                    apps = appsToShow,
                    folders = effectiveFolders,
                    workAppsSeparate = hasWorkProfile &&
                        (settings.workProfileLayout == WorkProfileLayout.START || settings.workProfileLayout == WorkProfileLayout.END),
                    workAtStart = settings.workProfileLayout == WorkProfileLayout.START,
                    allAppsByKey = allAppsByKey,
                    getIcon = getIcon,
                    onAppClick = onAppClick,
                    onFolderClick = onFolderClick,
                    onStartDragOut = onStartDragOut,
                    onUpdateDrag = onUpdateDrag,
                    onEndDrag = onEndDrag,
                )
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 4 }),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ApexColors.SurfaceDrawer)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            when (settings.tabAlignment) {
                TabAlignment.TOP -> Column(modifier = Modifier.fillMaxSize()) {
                    tabBarContent(false)
                    Box(modifier = Modifier.weight(1f)) { mainBody() }
                }
                TabAlignment.BOTTOM -> Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f)) { mainBody() }
                    tabBarContent(false)
                }
                TabAlignment.LEFT -> Row(modifier = Modifier.fillMaxSize()) {
                    tabBarContent(true)
                    Box(modifier = Modifier.weight(1f)) { mainBody() }
                }
                TabAlignment.RIGHT -> Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f)) { mainBody() }
                    tabBarContent(true)
                }
            }
        }
    }
}

private fun matchesQuery(app: AppInfo, query: String): Boolean {
    if (query.isBlank()) return true
    val q = query.trim().lowercase()
    return app.label.lowercase().contains(q) ||
        app.packageName.lowercase().contains(q) ||
        app.category.lowercase().contains(q)
}

@Composable
private fun CategorySuggestionCard(
    onKeepCategory: () -> Unit,
    onSwitchVertical: () -> Unit,
    onSwitchPaged: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xE6172554))
            .border(1.dp, ApexColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = ApexColors.Accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Smart Category Organization",
                color = ApexColors.TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            text = "Apps are automatically grouped on-device into OEM suites, Travel, Entertainment, and standard categories.",
            color = ApexColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onKeepCategory,
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1.1f),
            ) {
                Text("Keep Category Mode", color = Color(0xFF06202F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            OutlinedButton(
                onClick = onSwitchVertical,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text("Vertical", fontSize = 12.sp, maxLines = 1)
            }
            OutlinedButton(
                onClick = onSwitchPaged,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text("Paged", fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun WorkProfileHeader(
    isQuiet: Boolean,
    workCount: Int,
    onToggleQuiet: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x661E293B))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Work, contentDescription = null, tint = ApexColors.Accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isQuiet) "Work apps paused ($workCount)" else "Work profile active ($workCount)",
                color = ApexColors.TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Switch(
            checked = !isQuiet,
            onCheckedChange = { active -> onToggleQuiet(!active) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF06202F),
                checkedTrackColor = ApexColors.Accent,
            ),
        )
    }
}

@Composable
private fun DrawerControlStrip(
    isVertical: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    focusRequester: FocusRequester,
    showProfileTabs: Boolean,
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
) {
    if (isVertical) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(64.dp)
                .background(Color(0xAA0F172A))
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close drawer", tint = ApexColors.TextSecondary)
            }
            if (showProfileTabs) {
                VerticalRailTab(
                    label = "Home",
                    icon = Icons.Rounded.Person,
                    selected = selectedTabIndex == 0,
                    onClick = { onSelectTab(0) },
                )
                VerticalRailTab(
                    label = "Work",
                    icon = Icons.Rounded.Work,
                    selected = selectedTabIndex == 1,
                    onClick = { onSelectTab(1) },
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = { runCatching { focusRequester.requestFocus() } },
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x33FFFFFF)),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = ApexColors.TextPrimary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = ApexColors.TextPrimary)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xB80F172A))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showProfileTabs) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalTabPill(
                        label = "Personal",
                        icon = Icons.Rounded.Person,
                        selected = selectedTabIndex == 0,
                        onClick = { onSelectTab(0) },
                        modifier = Modifier.weight(1f),
                    )
                    HorizontalTabPill(
                        label = "Work",
                        icon = Icons.Rounded.Work,
                        selected = selectedTabIndex == 1,
                        onClick = { onSelectTab(1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close drawer", tint = ApexColors.TextSecondary)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0x33FFFFFF))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = ApexColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search apps…",
                                color = ApexColors.TextSecondary,
                                fontSize = 14.sp,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(color = ApexColors.TextPrimary, fontSize = 14.sp),
                            cursorBrush = SolidColor(ApexColors.Accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = ApexColors.TextSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onSearchChange("") },
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x28FFFFFF)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Launcher Settings",
                        tint = ApexColors.TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (selected) ApexColors.Accent else Color(0x24FFFFFF))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF06202F) else ApexColors.TextSecondary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color(0xFF06202F) else ApexColors.TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun VerticalRailTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ApexColors.Accent else Color(0x20FFFFFF))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color(0xFF06202F) else ApexColors.TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            color = if (selected) Color(0xFF06202F) else ApexColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryDrawerContent(
    apps: List<AppInfo>,
    folders: List<DrawerFolder>,
    allAppsByKey: Map<String, AppInfo>,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (DrawerFolder) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val grouped = remember(apps) { apps.groupBy { it.category } }
    val sortedCats = remember(grouped) { SmartCategoryEngine.sortCategories(grouped.keys) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (folders.isNotEmpty()) {
            item(key = "__drawer_folders__") {
                CategorySectionCard(
                    title = "Folders",
                    count = folders.size,
                ) {
                    val rows = folders.chunked(GRID_COLUMNS)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowFolders ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                rowFolders.forEach { folder ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        DraggableDrawerFolderItem(
                                            folder = folder,
                                            allAppsByKey = allAppsByKey,
                                            getIcon = getIcon,
                                            onFolderClick = onFolderClick,
                                            onStartDragOut = onStartDragOut,
                                            onUpdateDrag = onUpdateDrag,
                                            onEndDrag = onEndDrag,
                                        )
                                    }
                                }
                                repeat(GRID_COLUMNS - rowFolders.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        sortedCats.forEach { cat ->
            val catApps = grouped[cat].orEmpty()
            if (catApps.isNotEmpty()) {
                item(key = "cat_$cat") {
                    CategorySectionCard(title = cat, count = catApps.size) {
                        val rows = catApps.chunked(GRID_COLUMNS)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { rowApps ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    rowApps.forEach { app ->
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            DraggableDrawerAppItem(
                                                app = app,
                                                iconBitmap = getIcon(app),
                                                onAppClick = onAppClick,
                                                onStartDragOut = onStartDragOut,
                                                onUpdateDrag = onUpdateDrag,
                                                onEndDrag = onEndDrag,
                                            )
                                        }
                                    }
                                    repeat(GRID_COLUMNS - rowApps.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySectionCard(
    title: String,
    count: Int,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x881E293B))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = ApexColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = count.toString(),
                color = ApexColors.Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun VerticalDrawerContent(
    apps: List<AppInfo>,
    folders: List<DrawerFolder>,
    allAppsByKey: Map<String, AppInfo>,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (DrawerFolder) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(folders, key = { "df_${it.id}" }) { folder ->
            DraggableDrawerFolderItem(
                folder = folder,
                allAppsByKey = allAppsByKey,
                getIcon = getIcon,
                onFolderClick = onFolderClick,
                onStartDragOut = onStartDragOut,
                onUpdateDrag = onUpdateDrag,
                onEndDrag = onEndDrag,
            )
        }
        items(apps, key = { it.componentKey }) { app ->
            DraggableDrawerAppItem(
                app = app,
                iconBitmap = getIcon(app),
                onAppClick = onAppClick,
                onStartDragOut = onStartDragOut,
                onUpdateDrag = onUpdateDrag,
                onEndDrag = onEndDrag,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PagedDrawerContent(
    apps: List<AppInfo>,
    folders: List<DrawerFolder>,
    workAppsSeparate: Boolean,
    workAtStart: Boolean,
    allAppsByKey: Map<String, AppInfo>,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (DrawerFolder) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val pageSize = GRID_COLUMNS * 8
    val pages: List<Pair<List<DrawerFolder>, List<AppInfo>>> = remember(apps, folders, workAppsSeparate, workAtStart) {
        if (workAppsSeparate) {
            val personal = apps.filter { !it.isWorkProfile }
            val work = apps.filter { it.isWorkProfile }
            val personalPages = personal.chunked(pageSize).mapIndexed { idx, list ->
                (if (idx == 0) folders else emptyList()) to list
            }.ifEmpty { listOf(folders to emptyList()) }
            val workPages = work.chunked(pageSize).map { emptyList<DrawerFolder>() to it }
            if (workAtStart) workPages + personalPages else personalPages + workPages
        } else {
            val combinedPages = apps.chunked(pageSize).mapIndexed { idx, list ->
                (if (idx == 0) folders else emptyList()) to list
            }
            combinedPages.ifEmpty { listOf(folders to emptyList()) }
        }
    }

    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { pageIndex ->
            val (pageFolders, pageApps) = pages[pageIndex]
            LazyVerticalGrid(
                columns = GridCells.Fixed(GRID_COLUMNS),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(pageFolders, key = { "pdf_${it.id}" }) { folder ->
                    DraggableDrawerFolderItem(
                        folder = folder,
                        allAppsByKey = allAppsByKey,
                        getIcon = getIcon,
                        onFolderClick = onFolderClick,
                        onStartDragOut = onStartDragOut,
                        onUpdateDrag = onUpdateDrag,
                        onEndDrag = onEndDrag,
                    )
                }
                items(pageApps, key = { it.componentKey }) { app ->
                    DraggableDrawerAppItem(
                        app = app,
                        iconBitmap = getIcon(app),
                        onAppClick = onAppClick,
                        onStartDragOut = onStartDragOut,
                        onUpdateDrag = onUpdateDrag,
                        onEndDrag = onEndDrag,
                    )
                }
            }
        }
        if (pages.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (active) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) ApexColors.Accent else Color(0x55FFFFFF))
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableDrawerAppItem(
    app: AppInfo,
    iconBitmap: ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var rootPos by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    Box(
        modifier = Modifier
            .onGloballyPositioned { rootPos = it.positionInRoot() }
            .pointerInput(app.componentKey) {
                detectTapGestures(onTap = { onAppClick(app) })
            }
            .pointerInput(app.componentKey, rootPos) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartDragOut(
                            DragPayload(
                                source = DragSource.AppDrawer,
                                app = app,
                                startX = rootPos.x + offset.x,
                                startY = rootPos.y + offset.y,
                            )
                        )
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onUpdateDrag(dragAmount.x, dragAmount.y)
                    },
                    onDragEnd = onEndDrag,
                    onDragCancel = onEndDrag,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        LabeledAppIcon(
            app = app,
            iconBitmap = iconBitmap,
            iconSize = 48.dp,
        )
    }
}

@Composable
private fun DraggableDrawerFolderItem(
    folder: DrawerFolder,
    allAppsByKey: Map<String, AppInfo>,
    getIcon: (AppInfo) -> ImageBitmap?,
    onFolderClick: (DrawerFolder) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val folderApps = remember(folder.appKeys, allAppsByKey) {
        folder.appKeys.mapNotNull { allAppsByKey[it] }
    }
    var rootPos by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    Box(
        modifier = Modifier
            .onGloballyPositioned { rootPos = it.positionInRoot() }
            .pointerInput(folder.id) {
                detectTapGestures(onTap = { onFolderClick(folder) })
            }
            .pointerInput(folder.id, rootPos) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartDragOut(
                            DragPayload(
                                source = DragSource.AppDrawer,
                                drawerFolder = folder,
                                startX = rootPos.x + offset.x,
                                startY = rootPos.y + offset.y,
                            )
                        )
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onUpdateDrag(dragAmount.x, dragAmount.y)
                    },
                    onDragEnd = onEndDrag,
                    onDragCancel = onEndDrag,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        LabeledFolderIcon(
            title = folder.title,
            apps = folderApps,
            getIcon = getIcon,
            iconSize = 48.dp,
        )
    }
}
