package com.apex.launcher.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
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
    onDrawerOpenProgress: (Float) -> Unit = {},
    onClose: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val containerHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)
    val dismissThresholdPx = containerHeightPx * 0.18f
    val dismissVelocityPx = with(density) { 900.dp.toPx() }

    // 0f = fully open, 1f = fully closed
    val closeProgress = remember { Animatable(1f) }
    var shouldRender by remember { mutableStateOf(visible) }
    val isDrawerFullySettled = visible && closeProgress.value <= 0.001f

    val categoryGridState = rememberLazyGridState()
    val verticalGridState = rememberLazyGridState()

    fun triggerClose(initialVelocityPxPerSec: Float = 0f) {
        // Clear focus & hide keyboard immediately on frame 0
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        scope.launch {
            closeProgress.animateTo(
                targetValue = 1f,
                initialVelocity = (initialVelocityPxPerSec / containerHeightPx).coerceAtLeast(0f),
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f),
            )
            shouldRender = false
            searchQuery = ""
            onClose()
        }
    }

    LaunchedEffect(closeProgress.value) {
        onDrawerOpenProgress(1f - closeProgress.value)
    }

    LaunchedEffect(visible, settings.quickKeyboard) {
        if (visible) {
            shouldRender = true
            closeProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 680f),
            )
            if (settings.quickKeyboard) {
                runCatching {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
            }
        } else if (shouldRender) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            closeProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f),
            )
            shouldRender = false
            searchQuery = ""
        }
    }

    // Snap scroll states to very top (index = 0, offset = 0) right as drawer attaches
    LaunchedEffect(visible, shouldRender) {
        if (visible && shouldRender) {
            runCatching { categoryGridState.scrollToItem(0, 0) }
            runCatching { verticalGridState.scrollToItem(0, 0) }
        }
    }

    val dismissNestedScroll = remember(containerHeightPx, dismissThresholdPx, dismissVelocityPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val cur = closeProgress.value
                if (cur > 0f && available.y < 0f) {
                    val deltaP = (available.y / containerHeightPx)
                    val next = (cur + deltaP).coerceIn(0f, 1f)
                    scope.launch { closeProgress.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f) {
                    val next = (closeProgress.value + available.y / containerHeightPx).coerceIn(0f, 1f)
                    scope.launch { closeProgress.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val offsetPx = closeProgress.value * containerHeightPx
                if (offsetPx > dismissThresholdPx || (offsetPx > 40f && available.y > dismissVelocityPx)) {
                    triggerClose(available.y)
                } else {
                    closeProgress.animateTo(0f, animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f))
                }
                return Velocity.Zero
            }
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
            onClose = { triggerClose() },
        )
    }

    val mainBody: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            // Subtle pull-down dismiss handle at the very top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(containerHeightPx, dismissThresholdPx) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dy ->
                                val next = (closeProgress.value + dy / containerHeightPx).coerceIn(0f, 1f)
                                scope.launch { closeProgress.snapTo(next) }
                            },
                            onDragEnd = {
                                if (closeProgress.value * containerHeightPx > dismissThresholdPx) {
                                    triggerClose()
                                } else {
                                    scope.launch {
                                        closeProgress.animateTo(0f, animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f))
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    closeProgress.animateTo(0f, animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f))
                                }
                            },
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

            // Minimal top header: bold "All" ONLY (layout switching lives exclusively in Settings)
            DrawerHeaderBar()

            // Work Profile quiet-mode toggle appears EXCLUSIVELY inside the Work tab
            if (hasWorkProfile && useProfileTabs && selectedTabIndex == 1) {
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
                    gridState = categoryGridState,
                    userScrollEnabled = isDrawerFullySettled,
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
                    drawerColumns = settings.drawerColumns,
                    iconScalePercent = settings.drawerAppearance.iconScalePercent,
                    showLabels = settings.drawerAppearance.showLabels,
                    twoLineLabels = settings.drawerAppearance.twoLineLabels,
                    labelSizeSp = settings.drawerAppearance.labelSizeSp,
                    labelColor = resolveLabelColor(settings.drawerAppearance),
                    gridState = verticalGridState,
                    userScrollEnabled = isDrawerFullySettled,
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
                    drawerColumns = settings.drawerColumns,
                    drawerRows = settings.drawerRows,
                    iconScalePercent = settings.drawerAppearance.iconScalePercent,
                    showLabels = settings.drawerAppearance.showLabels,
                    twoLineLabels = settings.drawerAppearance.twoLineLabels,
                    labelSizeSp = settings.drawerAppearance.labelSizeSp,
                    labelColor = resolveLabelColor(settings.drawerAppearance),
                    workAppsSeparate = hasWorkProfile &&
                        (settings.workProfileLayout == WorkProfileLayout.START || settings.workProfileLayout == WorkProfileLayout.END),
                    workAtStart = settings.workProfileLayout == WorkProfileLayout.START,
                    allAppsByKey = allAppsByKey,
                    drawerOpenSignal = visible,
                    userScrollEnabled = isDrawerFullySettled,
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

    if (shouldRender) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = closeProgress.value
                    translationY = p * containerHeightPx * 0.35f
                    val s = lerp(1f, 0.94f, p)
                    scaleX = s
                    scaleY = s
                    alpha = 1f - (p * 1.25f).coerceIn(0f, 1f)
                }
                .nestedScroll(dismissNestedScroll)
                .pointerInput(containerHeightPx, dismissThresholdPx) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dy ->
                            if (dy > 0f || closeProgress.value > 0f) {
                                val next = (closeProgress.value + dy / containerHeightPx).coerceIn(0f, 1f)
                                scope.launch { closeProgress.snapTo(next) }
                            }
                        },
                        onDragEnd = {
                            if (closeProgress.value * containerHeightPx > dismissThresholdPx) {
                                triggerClose()
                            } else {
                                scope.launch {
                                    closeProgress.animateTo(0f, animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                closeProgress.animateTo(0f, animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f))
                            }
                        },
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
private fun DrawerHeaderBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "All",
            color = ApexColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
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
    gridState: LazyGridState,
    userScrollEnabled: Boolean,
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
        state = gridState,
        userScrollEnabled = userScrollEnabled,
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
                iconScalePercent = settings.drawerAppearance.iconScalePercent,
                showLabels = settings.drawerAppearance.showLabels,
                twoLineLabels = settings.drawerAppearance.twoLineLabels,
                labelSizeSp = settings.drawerAppearance.labelSizeSp,
                labelColor = resolveLabelColor(settings.drawerAppearance),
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
    iconScalePercent: Int,
    showLabels: Boolean,
    twoLineLabels: Boolean,
    labelSizeSp: Int,
    labelColor: Color,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onExpandFolder: () -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hasOverflow = apps.size >= 5
    val scale = (iconScalePercent / 100f).coerceIn(0.75f, 1.35f)
    val iconSize = ((if (compact) 36f else 50f) * scale).coerceIn(28f, 68f).dp
    val microSize = ((if (compact) 15f else 21f) * scale).coerceIn(11f, 28f).dp
    val cardPadding = if (compact) 8.dp else 12.dp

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
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.size(microSize),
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
        if (showLabels) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = folder.title,
                color = labelColor,
                fontSize = labelSizeSp.sp,
                lineHeight = (labelSizeSp + 2).sp,
                fontWeight = FontWeight.Medium,
                maxLines = if (twoLineLabels) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            )
        }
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
    drawerColumns: Int,
    iconScalePercent: Int,
    showLabels: Boolean,
    twoLineLabels: Boolean,
    labelSizeSp: Int,
    labelColor: Color,
    gridState: LazyGridState,
    userScrollEnabled: Boolean,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (DrawerFolder) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val iconSizeDp = (50f * (iconScalePercent / 100f)).coerceIn(34f, 70f).dp
    LazyVerticalGrid(
        state = gridState,
        userScrollEnabled = userScrollEnabled,
        columns = GridCells.Fixed(drawerColumns.coerceIn(4, 6)),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(folders, key = { "df_${it.id}" }) { folder ->
            DraggableDrawerFolderItem(
                folder = folder,
                allAppsByKey = allAppsByKey,
                iconSize = iconSizeDp,
                showLabels = showLabels,
                twoLineLabels = twoLineLabels,
                labelSizeSp = labelSizeSp,
                labelColor = labelColor,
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
                iconSize = iconSizeDp,
                showLabels = showLabels,
                twoLineLabels = twoLineLabels,
                labelSizeSp = labelSizeSp,
                labelColor = labelColor,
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
    drawerColumns: Int,
    drawerRows: Int,
    iconScalePercent: Int,
    showLabels: Boolean,
    twoLineLabels: Boolean,
    labelSizeSp: Int,
    labelColor: Color,
    workAppsSeparate: Boolean,
    workAtStart: Boolean,
    allAppsByKey: Map<String, AppInfo>,
    drawerOpenSignal: Boolean,
    userScrollEnabled: Boolean,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (DrawerFolder) -> Unit,
    onStartDragOut: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val cols = drawerColumns.coerceIn(4, 6)
    val rows = drawerRows.coerceIn(5, 10)
    val pageSize = cols * rows
    val iconSizeDp = (50f * (iconScalePercent / 100f)).coerceIn(34f, 70f).dp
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

    LaunchedEffect(drawerOpenSignal) {
        if (drawerOpenSignal) {
            pagerState.scrollToPage(0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = userScrollEnabled,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { pageIndex ->
            val (pageFolders, pageApps) = pages[pageIndex]
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(pageFolders, key = { "pdf_${it.id}" }) { folder ->
                    DraggableDrawerFolderItem(
                        folder = folder,
                        allAppsByKey = allAppsByKey,
                        iconSize = iconSizeDp,
                        showLabels = showLabels,
                        twoLineLabels = twoLineLabels,
                        labelSizeSp = labelSizeSp,
                        labelColor = labelColor,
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
                        iconSize = iconSizeDp,
                        showLabels = showLabels,
                        twoLineLabels = twoLineLabels,
                        labelSizeSp = labelSizeSp,
                        labelColor = labelColor,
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

private fun resolveLabelColor(cfg: com.apex.launcher.model.SurfaceAppearanceConfig): Color = when (cfg.labelColorMode) {
    com.apex.launcher.model.LabelColorMode.AUTO -> ApexColors.TextPrimary
    com.apex.launcher.model.LabelColorMode.LIGHT -> ApexColors.TextPrimary
    com.apex.launcher.model.LabelColorMode.DARK -> Color(0xFF1A1C1E)
    com.apex.launcher.model.LabelColorMode.CUSTOM -> Color(cfg.customLabelColorArgb.toULong())
}

@Composable
private fun DraggableDrawerAppItem(
    app: AppInfo,
    iconBitmap: ImageBitmap?,
    iconSize: androidx.compose.ui.unit.Dp = 54.dp,
    showLabels: Boolean = true,
    twoLineLabels: Boolean = false,
    labelSizeSp: Int = 12,
    labelColor: Color = ApexColors.TextPrimary,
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
            showLabel = showLabels,
            twoLineLabels = twoLineLabels,
            labelSizeSp = labelSizeSp,
            labelColor = labelColor,
            iconSize = iconSize,
        )
    }
}

@Composable
private fun DraggableDrawerFolderItem(
    folder: DrawerFolder,
    allAppsByKey: Map<String, AppInfo>,
    iconSize: androidx.compose.ui.unit.Dp = 54.dp,
    showLabels: Boolean = true,
    twoLineLabels: Boolean = false,
    labelSizeSp: Int = 12,
    labelColor: Color = ApexColors.TextPrimary,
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
            showLabel = showLabels,
            twoLineLabels = twoLineLabels,
            labelSizeSp = labelSizeSp,
            labelColor = labelColor,
            iconSize = iconSize,
        )
    }
}
