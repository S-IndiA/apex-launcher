package com.apex.launcher.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apex.launcher.data.SmartCategoryEngine
import com.apex.launcher.model.AppInfo
import com.apex.launcher.model.CategorySortOrder
import com.apex.launcher.model.DragPayload
import com.apex.launcher.model.DragSource
import com.apex.launcher.model.DrawerFolder
import com.apex.launcher.model.DrawerLayoutMode
import com.apex.launcher.model.GRID_COLUMNS
import com.apex.launcher.model.LauncherSettings
import com.apex.launcher.model.TabAlignment
import com.apex.launcher.model.WorkProfileLayout
import com.apex.launcher.ui.components.CircularAppBadge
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
    onOpenCategoryManager: () -> Unit,
    onKeepCategoryMode: () -> Unit,
    onSwitchDrawerMode: (DrawerLayoutMode) -> Unit,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onClose: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Swipe-down to dismiss drawer smoothly via NestedScrollConnection
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
        label = "drawerSwipeOffset",
    )
    val dismissNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (dragOffsetY > 0f && available.y < 0f) {
                    val consumed = available.y.coerceAtLeast(-dragOffsetY)
                    dragOffsetY += consumed
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f) {
                    dragOffsetY = (dragOffsetY + available.y).coerceAtLeast(0f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (dragOffsetY > 180f || (dragOffsetY > 60f && available.y > 900f)) {
                    dragOffsetY = 0f
                    keyboardController?.hide()
                    onClose()
                } else {
                    dragOffsetY = 0f
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(visible, settings.quickKeyboard) {
        dragOffsetY = 0f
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
            onClose = {
                keyboardController?.hide()
                onClose()
            },
        )
    }

    val mainBody: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            // Subtle pull-down dismiss handle at the very top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dy ->
                                if (dy > 0 || dragOffsetY > 0) {
                                    dragOffsetY = (dragOffsetY + dy).coerceAtLeast(0f)
                                }
                            },
                            onDragEnd = {
                                if (dragOffsetY > 150f) {
                                    dragOffsetY = 0f
                                    keyboardController?.hide()
                                    onClose()
                                } else {
                                    dragOffsetY = 0f
                                }
                            },
                            onDragCancel = { dragOffsetY = 0f },
                        )
                    }
                    .padding(top = 8.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x55FFFFFF)),
                )
            }

            // Windows 11 Start Menu Header Bar: "All" bolded left + "View: Category ▾" pill right
            DrawerHeaderBar(
                settings = settings,
                onSwitchMode = { onUpdateSettings(settings.copy(drawerLayoutMode = it, categoryOnboardingCompleted = true)) },
                onUpdateColumns = { onUpdateSettings(settings.copy(categoryGridColumns = it)) },
                onUpdateSortOrder = { onUpdateSettings(settings.copy(categorySortOrder = it)) },
                onOpenCategoryManager = onOpenCategoryManager,
            )

            // Work Profile quick-access toggle header (when a Work Profile exists)
            if (hasWorkProfile) {
                WorkProfileHeader(
                    isQuiet = isWorkQuiet,
                    workCount = workApps.size,
                    onToggleQuiet = onToggleWorkQuiet,
                )
            }

            // First-Launch Setup Suggestion Banner recommending Smart Category View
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
                DrawerLayoutMode.CATEGORY -> Windows11CategoryDrawerContent(
                    apps = appsToShow,
                    folders = effectiveFolders,
                    settings = settings,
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
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 3 }),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = animatedOffsetY
                }
                .nestedScroll(dismissNestedScroll)
                .pointerInput(visible) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dy ->
                            if (dy > 0f || dragOffsetY > 0f) {
                                dragOffsetY = (dragOffsetY + dy).coerceAtLeast(0f)
                            }
                        },
                        onDragEnd = {
                            if (dragOffsetY > 140f) {
                                dragOffsetY = 0f
                                keyboardController?.hide()
                                onClose()
                            } else {
                                dragOffsetY = 0f
                            }
                        },
                        onDragCancel = { dragOffsetY = 0f },
                    )
                }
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
private fun DrawerHeaderBar(
    settings: LauncherSettings,
    onSwitchMode: (DrawerLayoutMode) -> Unit,
    onUpdateColumns: (Int) -> Unit,
    onUpdateSortOrder: (CategorySortOrder) -> Unit,
    onOpenCategoryManager: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "All",
            color = ApexColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xD8242429))
                        .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(50))
                        .clickable { menuExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "View: ${settings.drawerLayoutMode.label}",
                        color = ApexColors.TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = "Change view",
                        tint = ApexColors.TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DrawerLayoutMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (mode == settings.drawerLayoutMode) "✓ ${mode.label}" else mode.label,
                                    fontWeight = if (mode == settings.drawerLayoutMode) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSwitchMode(mode)
                            },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(if (settings.categoryGridColumns == 2) "✓ 2 Columns" else "2 Columns") },
                        onClick = {
                            menuExpanded = false
                            onUpdateColumns(2)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (settings.categoryGridColumns == 3) "✓ 3 Columns" else "3 Columns") },
                        onClick = {
                            menuExpanded = false
                            onUpdateColumns(3)
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(if (settings.categorySortOrder == CategorySortOrder.ALPHABETICAL) "✓ Sort: A–Z" else "Sort: A–Z") },
                        onClick = {
                            menuExpanded = false
                            onUpdateSortOrder(CategorySortOrder.ALPHABETICAL)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (settings.categorySortOrder == CategorySortOrder.CUSTOM) "✓ Sort: Custom" else "Sort: Custom") },
                        onClick = {
                            menuExpanded = false
                            onUpdateSortOrder(CategorySortOrder.CUSTOM)
                        },
                    )
                }
            }
            if (settings.drawerLayoutMode == DrawerLayoutMode.CATEGORY) {
                IconButton(
                    onClick = onOpenCategoryManager,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xD8242429))
                        .border(1.dp, Color(0x28FFFFFF), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Customize categories",
                        tint = ApexColors.Accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Windows 11 Start Menu-style Category View:
 * - 2 or 3 rounded-square folder cards side-by-side (`#1F1F1F`–`#262626` translucent)
 * - Category name centered directly underneath each card
 * - Internal 2×2 grid of circular app icons:
 *   - 1–4 apps: placed directly in 2×2 slots
 *   - 5+ apps: first 3 icons full-size, bottom-right slot = 2×2 micro-cluster of next 4 icons
 * - Tapping a full-size icon launches that app directly; tapping card/cluster expands modal
 */
@Composable
private fun Windows11CategoryDrawerContent(
    apps: List<AppInfo>,
    folders: List<DrawerFolder>,
    settings: LauncherSettings,
    allAppsByKey: Map<String, AppInfo>,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (DrawerFolder) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val grouped = remember(apps) { apps.groupBy { it.category } }
    val allCategoryKeys = remember(grouped, settings.customCategories, settings.hiddenCategories) {
        val raw = (grouped.keys + settings.customCategories).distinct()
            .filterNot { it in settings.hiddenCategories }
        raw
    }

    val orderedKeys = remember(allCategoryKeys, settings.categorySortOrder, settings.customCategoryOrder) {
        when (settings.categorySortOrder) {
            CategorySortOrder.ALPHABETICAL -> allCategoryKeys.sortedBy {
                (settings.categoryRenames[it] ?: it).lowercase()
            }
            CategorySortOrder.CUSTOM -> {
                val customIdx = settings.customCategoryOrder.withIndex().associate { it.value to it.index }
                allCategoryKeys.sortedWith(
                    compareBy<String> { customIdx[it] ?: Int.MAX_VALUE }.thenBy {
                        (settings.categoryRenames[it] ?: it).lowercase()
                    }
                )
            }
        }
    }

    val cards = remember(orderedKeys, grouped, folders, settings.categoryRenames) {
        val customFolders = folders.map { it to false }
        val categoryFolders = orderedKeys.mapNotNull { key ->
            val catApps = grouped[key].orEmpty()
            if (catApps.isEmpty() && key !in settings.customCategories) return@mapNotNull null
            DrawerFolder(
                id = "cat::$key",
                title = settings.categoryRenames[key] ?: key,
                appKeys = catApps.map { it.componentKey },
            ) to true
        }
        customFolders + categoryFolders
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(settings.categoryGridColumns.coerceIn(2, 3)),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(cards, key = { (folder, _) -> folder.id }) { (folder, _) ->
            val folderApps = remember(folder.appKeys, allAppsByKey) {
                folder.appKeys.mapNotNull { allAppsByKey[it] }
            }
            Windows11CategoryCard(
                folder = folder,
                apps = folderApps,
                compact = settings.categoryGridColumns == 3,
                getIcon = getIcon,
                onAppClick = onAppClick,
                onExpandFolder = { onFolderClick(folder) },
                onStartDragOut = onStartDragOut,
                onUpdateDrag = onUpdateDrag,
                onEndDrag = onEndDrag,
            )
        }
    }
}

@Composable
private fun Windows11CategoryCard(
    folder: DrawerFolder,
    apps: List<AppInfo>,
    compact: Boolean,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onExpandFolder: () -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hasOverflow = apps.size >= 5
    val iconSize = if (compact) 34.dp else 48.dp
    val microSize = if (compact) 14.dp else 20.dp
    val cardPadding = if (compact) 10.dp else 14.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xDC222226))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                .clickable(onClick = onExpandFolder)
                .padding(cardPadding),
            contentAlignment = Alignment.Center,
        ) {
            if (apps.isEmpty()) {
                Text(
                    text = "Empty",
                    color = ApexColors.TextSecondary,
                    fontSize = 11.sp,
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Top row (slots 0 & 1)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryCardIconSlot(
                            app = apps.getOrNull(0),
                            iconSize = iconSize,
                            getIcon = getIcon,
                            onAppClick = onAppClick,
                            onStartDragOut = onStartDragOut,
                            onUpdateDrag = onUpdateDrag,
                            onEndDrag = onEndDrag,
                            haptics = haptics,
                            modifier = Modifier.weight(1f),
                        )
                        CategoryCardIconSlot(
                            app = apps.getOrNull(1),
                            iconSize = iconSize,
                            getIcon = getIcon,
                            onAppClick = onAppClick,
                            onStartDragOut = onStartDragOut,
                            onUpdateDrag = onUpdateDrag,
                            onEndDrag = onEndDrag,
                            haptics = haptics,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Bottom row (slot 2 + either slot 3 OR 2×2 micro-cluster of apps 3..6)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryCardIconSlot(
                            app = apps.getOrNull(2),
                            iconSize = iconSize,
                            getIcon = getIcon,
                            onAppClick = onAppClick,
                            onStartDragOut = onStartDragOut,
                            onUpdateDrag = onUpdateDrag,
                            onEndDrag = onEndDrag,
                            haptics = haptics,
                            modifier = Modifier.weight(1f),
                        )
                        if (hasOverflow) {
                            // 4th slot: 2×2 micro-cluster of next 4 app icons
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onExpandFolder),
                                contentAlignment = Alignment.Center,
                            ) {
                                val cluster = apps.drop(3).take(4)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    for (r in 0..1) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            for (c in 0..1) {
                                                val micro = cluster.getOrNull(r * 2 + c)
                                                if (micro != null) {
                                                    val bmp = getIcon(micro)
                                                    if (bmp != null) {
                                                        Image(
                                                            bitmap = bmp,
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(microSize)
                                                                .clip(CircleShape),
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(microSize)
                                                                .clip(CircleShape)
                                                                .background(ApexColors.AccentSoft),
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.size(microSize))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            CategoryCardIconSlot(
                                app = apps.getOrNull(3),
                                iconSize = iconSize,
                                getIcon = getIcon,
                                onAppClick = onAppClick,
                                onStartDragOut = onStartDragOut,
                                onUpdateDrag = onUpdateDrag,
                                onEndDrag = onEndDrag,
                                haptics = haptics,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = folder.title,
            color = ApexColors.TextPrimary,
            fontSize = if (compact) 11.5.sp else 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun CategoryCardIconSlot(
    app: AppInfo?,
    iconSize: androidx.compose.ui.unit.Dp,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    modifier: Modifier = Modifier,
) {
    var rootPos by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .onGloballyPositioned { rootPos = it.positionInRoot() }
            .then(
                if (app != null) {
                    Modifier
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
                        }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (app != null) {
            CircularAppBadge(
                app = app,
                iconBitmap = getIcon(app),
                size = iconSize,
            )
        }
    }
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
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xE6172554))
            .border(1.dp, ApexColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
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
                text = "Smart Category View",
                color = ApexColors.TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            text = "Apps are organized into Windows-style 2×2 category folders (OEM suites, Travel, Entertainment, and more). Tap any of the top 3 icons to launch directly.",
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
            .padding(horizontal = 16.dp, vertical = 4.dp)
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
    var rootPos by remember { mutableStateOf(Offset.Zero) }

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
    var rootPos by remember { mutableStateOf(Offset.Zero) }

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
