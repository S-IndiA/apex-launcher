package com.apex.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apex.launcher.model.AppInfo
import com.apex.launcher.model.DOCK_SLOTS
import com.apex.launcher.model.DockEntry
import com.apex.launcher.model.DragPayload
import com.apex.launcher.model.DragSource
import com.apex.launcher.model.GRID_COLUMNS
import com.apex.launcher.model.GRID_ROWS
import com.apex.launcher.model.GridBounds
import com.apex.launcher.model.LauncherSettings
import com.apex.launcher.model.WorkspaceItem
import com.apex.launcher.ui.components.AnimatedClockWidget
import com.apex.launcher.ui.components.CircularAppBadge
import com.apex.launcher.ui.components.CircularFolderBadge
import com.apex.launcher.ui.components.LabeledAppIcon
import com.apex.launcher.ui.components.LabeledFolderIcon
import com.apex.launcher.ui.theme.ApexColors
import kotlin.math.roundToInt

data class HomeDropZones(
    val gridRect: Rect = Rect.Zero,
    val dockRect: Rect = Rect.Zero,
    val cellWidthPx: Float = 0f,
    val cellHeightPx: Float = 0f,
    val dockSlotWidthPx: Float = 0f,
)

@Composable
fun HomeScreen(
    settings: LauncherSettings,
    workspaceItems: List<WorkspaceItem>,
    dockEntries: List<DockEntry>,
    allAppsByKey: Map<String, AppInfo>,
    isLightWallpaper: Boolean,
    isEditMode: Boolean,
    activeDrag: DragPayload?,
    dragPointerX: Float,
    dragPointerY: Float,
    dropZones: HomeDropZones,
    onGridPositioned: (Rect, Float, Float) -> Unit,
    onDockPositioned: (Rect, Float) -> Unit,
    getIcon: (AppInfo) -> ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onFolderClick: (WorkspaceItem.FolderItem) -> Unit,
    onClockBoundsChanged: (GridBounds) -> Unit,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onOpenDrawer: () -> Unit,
    onSwipeDownNotifications: () -> Unit,
    onDoubleTapLock: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenClockApp: () -> Unit,
    onStartDrag: (DragPayload) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
    onEditAppIcon: (AppInfo) -> Unit = {},
    onOpenAppInfo: (AppInfo) -> Unit = {},
    onRemoveHomeItem: (String) -> Unit = {},
    onRemoveDockSlot: (Int) -> Unit = {},
    onUninstallApp: (AppInfo) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val homeCfg = settings.homeAppearance
    val dockCfg = settings.dockAppearance
    val homeLabelColor = when (homeCfg.labelColorMode) {
        com.apex.launcher.model.LabelColorMode.AUTO -> if (isLightWallpaper) Color(0xFF1A1C1E) else ApexColors.TextPrimary
        com.apex.launcher.model.LabelColorMode.LIGHT -> ApexColors.TextPrimary
        com.apex.launcher.model.LabelColorMode.DARK -> Color(0xFF1A1C1E)
        com.apex.launcher.model.LabelColorMode.CUSTOM -> Color(homeCfg.customLabelColorArgb.toULong())
    }
    val dockLabelColor = when (dockCfg.labelColorMode) {
        com.apex.launcher.model.LabelColorMode.AUTO -> if (isLightWallpaper) Color(0xFF1A1C1E) else ApexColors.TextPrimary
        com.apex.launcher.model.LabelColorMode.LIGHT -> ApexColors.TextPrimary
        com.apex.launcher.model.LabelColorMode.DARK -> Color(0xFF1A1C1E)
        com.apex.launcher.model.LabelColorMode.CUSTOM -> Color(dockCfg.customLabelColorArgb.toULong())
    }
    val homeCols = settings.homeColumns.coerceIn(4, 6)
    val homeRows = settings.homeRows.coerceIn(6, 10)
    val dockCols = settings.dockColumns.coerceIn(3, 6)
    val scaledHomeIconDp = (52f * (homeCfg.iconScalePercent / 100f)).coerceIn(34f, 74f).dp
    val scaledDockIconDp = (54f * (dockCfg.iconScalePercent / 100f)).coerceIn(36f, 72f).dp
    val homeScale by animateFloatAsState(
        targetValue = if (isEditMode) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.82f),
        label = "homeScale",
    )

    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    var contextMenuApp by remember { mutableStateOf<AppInfo?>(null) }
    var contextMenuHomeId by remember { mutableStateOf<String?>(null) }
    var contextMenuDockSlot by remember { mutableStateOf<Int?>(null) }

    // Determine hovered grid cell / dock slot while dragging
    val hoveredGridCell: Pair<Int, Int>? = if (activeDrag != null && dropZones.gridRect.contains(Offset(dragPointerX, dragPointerY)) &&
        dropZones.cellWidthPx > 0f && dropZones.cellHeightPx > 0f
    ) {
        val c = ((dragPointerX - dropZones.gridRect.left) / dropZones.cellWidthPx).toInt().coerceIn(0, homeCols - 1)
        val r = ((dragPointerY - dropZones.gridRect.top) / dropZones.cellHeightPx).toInt().coerceIn(0, homeRows - 1)
        c to r
    } else null

    val hoveredDockSlot: Int? = if (activeDrag != null && dropZones.dockRect.contains(Offset(dragPointerX, dragPointerY)) &&
        dropZones.dockSlotWidthPx > 0f
    ) {
        ((dragPointerX - dropZones.dockRect.left) / dropZones.dockSlotWidthPx).toInt().coerceIn(0, dockCols - 1)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .scale(homeScale)
            .pointerInput(isEditMode, settings.doubleTapToLockEnabled) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!isEditMode && settings.doubleTapToLockEnabled) {
                            onDoubleTapLock()
                        }
                    },
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEnterEditMode()
                    },
                    onTap = {
                        if (isEditMode) onExitEditMode()
                    },
                )
            }
            .pointerInput(isEditMode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pinchZoom = 1f
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoom = event.calculateZoom()
                            pinchZoom *= zoom
                            if (!isEditMode && pinchZoom < 0.85f) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEnterEditMode()
                                pinchZoom = 1f
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(isEditMode, settings.swipeDownNotificationsEnabled) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDragAccum = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        verticalDragAccum += dragAmount
                    },
                    onDragEnd = {
                        if (!isEditMode) {
                            if (verticalDragAccum < -100f) {
                                onOpenDrawer()
                            } else if (verticalDragAccum > 110f && settings.swipeDownNotificationsEnabled) {
                                onSwipeDownNotifications()
                            }
                        }
                        verticalDragAccum = 0f
                    },
                    onDragCancel = { verticalDragAccum = 0f },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp),
        ) {
            // 5×8 Workspace Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp)
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        val size: IntSize = coords.size
                        val rect = Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height)
                        onGridPositioned(
                            rect,
                            size.width / homeCols.toFloat(),
                            size.height / homeRows.toFloat(),
                        )
                    },
            ) {
                val cellW = dropZones.cellWidthPx
                val cellH = dropZones.cellHeightPx

                // Subtle grid cell guides when dragging or in Edit Mode
                if ((isEditMode || activeDrag != null) && cellW > 0f && cellH > 0f) {
                    for (r in 0 until homeRows) {
                        for (c in 0 until homeCols) {
                            val isClock = settings.clockBounds.contains(c, r)
                            val isHovered = hoveredGridCell == (c to r)
                            val borderColor = when {
                                isHovered && isClock -> ApexColors.Danger
                                isHovered -> ApexColors.Accent
                                isEditMode && !isClock -> Color(0x28FFFFFF)
                                else -> Color.Transparent
                            }
                            val fillColor = when {
                                isHovered && isClock -> ApexColors.DangerSoft
                                isHovered -> ApexColors.AccentSoft
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (c * cellW).roundToInt(),
                                            (r * cellH).roundToInt(),
                                        )
                                    }
                                    .size(
                                        width = with(density) { cellW.toDp() },
                                        height = with(density) { cellH.toDp() },
                                    )
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (borderColor != Color.Transparent) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(fillColor)
                                            .border(1.5.dp, borderColor, CircleShape),
                                    )
                                }
                            }
                        }
                    }
                }

                // Resizable & Animated Clock Widget (default 5×4: rows 0..3, cols 0..4)
                if (cellW > 0f && cellH > 0f) {
                    val b = settings.clockBounds
                    AnimatedClockWidget(
                        bounds = b,
                        cellWidthPx = cellW,
                        cellHeightPx = cellH,
                        clockStyle = settings.clockStyle,
                        use24Hour = settings.use24HourClock,
                        isLightWallpaper = isLightWallpaper,
                        isEditMode = isEditMode,
                        onEnterResizeMode = onEnterEditMode,
                        onExitResizeMode = onExitEditMode,
                        onBoundsChanged = onClockBoundsChanged,
                        onOpenClockApp = onOpenClockApp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (b.column * cellW).roundToInt(),
                                    (b.row * cellH).roundToInt(),
                                )
                            }
                            .size(
                                width = with(density) { (b.colSpan * cellW).toDp() },
                                height = with(density) { (b.rowSpan * cellH).toDp() },
                            ),
                    )
                }

                // Home screen apps & folders
                if (cellW > 0f && cellH > 0f) {
                    workspaceItems.forEach { item ->
                        if (settings.clockBounds.contains(item.column, item.row)) return@forEach
                        val isBeingDragged = (activeDrag?.source as? DragSource.HomeGrid)?.itemId == item.id
                        if (isBeingDragged) return@forEach

                        val startX = dropZones.gridRect.left + (item.column + 0.5f) * cellW
                        val startY = dropZones.gridRect.top + (item.row + 0.5f) * cellH

                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (item.column * cellW).roundToInt(),
                                        (item.row * cellH).roundToInt(),
                                    )
                                }
                                .size(
                                    width = with(density) { cellW.toDp() },
                                    height = with(density) { cellH.toDp() },
                                )
                                .pointerInput(item.id, item.column, item.row, isEditMode) {
                                    detectTapGestures(
                                        onTap = {
                                            when (item) {
                                                is WorkspaceItem.AppItem -> {
                                                    val app = allAppsByKey[item.componentKey] ?: return@detectTapGestures
                                                    if (isEditMode) {
                                                        contextMenuApp = app
                                                        contextMenuHomeId = item.id
                                                        contextMenuDockSlot = null
                                                    } else {
                                                        onAppClick(app)
                                                    }
                                                }
                                                is WorkspaceItem.FolderItem -> onFolderClick(item)
                                            }
                                        },
                                    )
                                }
                                .pointerInput(item.id, item.column, item.row, startX, startY) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { offset ->
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onStartDrag(
                                                DragPayload(
                                                    source = DragSource.HomeGrid(item.id, item.column, item.row),
                                                    workspaceItem = item,
                                                    startX = dropZones.gridRect.left + item.column * cellW + offset.x,
                                                    startY = dropZones.gridRect.top + item.row * cellH + offset.y,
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
                            when (item) {
                                is WorkspaceItem.AppItem -> {
                                    val app = allAppsByKey[item.componentKey]
                                    if (app != null) {
                                        LabeledAppIcon(
                                            app = app,
                                            iconBitmap = getIcon(app),
                                            showLabel = homeCfg.showLabels,
                                            twoLineLabels = homeCfg.twoLineLabels,
                                            labelSizeSp = homeCfg.labelSizeSp,
                                            labelColor = homeLabelColor,
                                            iconSize = scaledHomeIconDp,
                                        )
                                    }
                                }
                                is WorkspaceItem.FolderItem -> {
                                    val folderApps = item.appKeys.mapNotNull { allAppsByKey[it] }
                                    LabeledFolderIcon(
                                        title = item.title,
                                        apps = folderApps,
                                        getIcon = getIcon,
                                        showLabel = homeCfg.showLabels,
                                        twoLineLabels = homeCfg.twoLineLabels,
                                        labelSizeSp = homeCfg.labelSizeSp,
                                        labelColor = homeLabelColor,
                                        iconSize = scaledHomeIconDp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Edit Home Screen Control Bar (when active)
            AnimatedVisibility(
                visible = isEditMode,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(ApexColors.SurfaceGlassElevated)
                        .border(1.dp, ApexColors.Hairline, RoundedCornerShape(22.dp))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditActionButton(Icons.Rounded.Wallpaper, "Wallpaper", onOpenWallpaperPicker)
                    EditActionButton(Icons.Rounded.Schedule, "Reset Clock") {
                        onClockBoundsChanged(GridBounds(0, 0, 5, 4))
                    }
                    EditActionButton(Icons.Rounded.GridView, "Drawer", onOpenDrawer)
                    EditActionButton(Icons.Rounded.Settings, "Settings", onOpenSettings)
                    EditActionButton(Icons.Rounded.Check, "Done", onExitEditMode)
                }
            }

            // Fixed 5-Icon Dock (respecting navigation bar insets)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp, top = 4.dp)
                    .height(74.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0x400F172A))
                    .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(30.dp))
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        val size = coords.size
                        onDockPositioned(
                            Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height),
                            size.width / dockCols.toFloat(),
                        )
                    },
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (slot in 0 until dockCols) {
                        val entry = dockEntries.firstOrNull { it.slot == slot }
                        val item = entry?.item
                        val isHovered = hoveredDockSlot == slot
                        val isBeingDragged = item != null && (activeDrag?.source as? DragSource.Dock)?.slot == slot

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(74.dp)
                                .then(
                                    if (item != null) {
                                        Modifier
                                .pointerInput(slot, item.id, isEditMode) {
                                    detectTapGestures(
                                        onTap = {
                                            when (item) {
                                                is WorkspaceItem.AppItem -> {
                                                    val app = allAppsByKey[item.componentKey] ?: return@detectTapGestures
                                                    if (isEditMode) {
                                                        contextMenuApp = app
                                                        contextMenuHomeId = null
                                                        contextMenuDockSlot = slot
                                                    } else {
                                                        onAppClick(app)
                                                    }
                                                }
                                                is WorkspaceItem.FolderItem -> onFolderClick(item)
                                            }
                                        },
                                    )
                                }
                                            .pointerInput(slot, item.id, dropZones.dockRect, dropZones.dockSlotWidthPx) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = { offset ->
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onStartDrag(
                                                            DragPayload(
                                                                source = DragSource.Dock(slot, item.id),
                                                                workspaceItem = item,
                                                                startX = dropZones.dockRect.left + slot * dropZones.dockSlotWidthPx + offset.x,
                                                                startY = dropZones.dockRect.top + offset.y,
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
                            if (isHovered) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(ApexColors.AccentSoft)
                                        .border(1.8.dp, ApexColors.Accent, CircleShape),
                                )
                            }
                            if (!isBeingDragged) {
                                when (item) {
                                    is WorkspaceItem.AppItem -> {
                                        val app = allAppsByKey[item.componentKey]
                                        if (app != null) {
                                            LabeledAppIcon(
                                                app = app,
                                                iconBitmap = getIcon(app),
                                                showLabel = dockCfg.showLabels,
                                                twoLineLabels = dockCfg.twoLineLabels,
                                                labelSizeSp = dockCfg.labelSizeSp,
                                                labelColor = dockLabelColor,
                                                iconSize = scaledDockIconDp,
                                            )
                                        }
                                    }
                                    is WorkspaceItem.FolderItem -> {
                                        val folderApps = item.appKeys.mapNotNull { allAppsByKey[it] }
                                        LabeledFolderIcon(
                                            title = item.title,
                                            apps = folderApps,
                                            getIcon = getIcon,
                                            showLabel = dockCfg.showLabels,
                                            twoLineLabels = dockCfg.twoLineLabels,
                                            labelSizeSp = dockCfg.labelSizeSp,
                                            labelColor = dockLabelColor,
                                            iconSize = scaledDockIconDp,
                                        )
                                    }
                                    null -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }

        // Home / Dock Icon Context Menu (Edit Icon, App Info, Remove, Uninstall)
        if (contextMenuApp != null) {
            val targetApp = contextMenuApp!!
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { contextMenuApp = null },
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Icon") },
                        onClick = {
                            contextMenuApp = null
                            onEditAppIcon(targetApp)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("App Info") },
                        onClick = {
                            contextMenuApp = null
                            onOpenAppInfo(targetApp)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Remove") },
                        onClick = {
                            val homeId = contextMenuHomeId
                            val dockSlot = contextMenuDockSlot
                            contextMenuApp = null
                            if (homeId != null) onRemoveHomeItem(homeId)
                            else if (dockSlot != null) onRemoveDockSlot(dockSlot)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Uninstall", color = ApexColors.Danger) },
                        onClick = {
                            contextMenuApp = null
                            onUninstallApp(targetApp)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EditActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = ApexColors.TextPrimary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = ApexColors.TextSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
