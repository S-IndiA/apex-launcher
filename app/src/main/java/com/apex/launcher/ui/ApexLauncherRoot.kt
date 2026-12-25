package com.apex.launcher.ui

import android.content.Intent
import android.provider.AlarmClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.apex.launcher.data.AppLoader
import com.apex.launcher.data.LauncherRepository
import com.apex.launcher.model.AppInfo
import com.apex.launcher.model.DOCK_SLOTS
import com.apex.launcher.model.DockEntry
import com.apex.launcher.model.DragPayload
import com.apex.launcher.model.DragSource
import com.apex.launcher.model.DrawerFolder
import com.apex.launcher.model.DrawerLayoutMode
import com.apex.launcher.model.GRID_COLUMNS
import com.apex.launcher.model.GRID_ROWS
import com.apex.launcher.model.GridBounds
import com.apex.launcher.model.LauncherSettings
import com.apex.launcher.model.WorkspaceItem
import com.apex.launcher.system.SystemActions
import com.apex.launcher.ui.components.DragOverlay
import com.apex.launcher.ui.components.FolderOverlay
import com.apex.launcher.ui.drawer.AppDrawer
import com.apex.launcher.ui.home.HomeDropZones
import com.apex.launcher.ui.home.HomeScreen
import com.apex.launcher.ui.settings.SettingsScreen
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun ApexLauncherRoot(
    openSettingsInitially: Boolean = false,
    openSettingsRequestCount: Int = 0,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val repository = remember { LauncherRepository(context.applicationContext) }
    val appLoader = remember { AppLoader(context.applicationContext) }

    var settings by remember { mutableStateOf(LauncherSettings()) }
    var workspaceItems by remember { mutableStateOf<List<WorkspaceItem>>(emptyList()) }
    var dockEntries by remember { mutableStateOf((0 until DOCK_SLOTS).map { DockEntry(it, null) }) }
    var drawerFolders by remember { mutableStateOf<List<DrawerFolder>>(emptyList()) }
    var categoryOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var allApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var hasWorkProfile by remember { mutableStateOf(false) }
    var isWorkQuiet by remember { mutableStateOf(false) }
    var isLightWallpaper by remember { mutableStateOf(false) }

    var isDrawerOpen by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(openSettingsInitially) }
    var isEditMode by remember { mutableStateOf(false) }
    var showLockPermissionDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openSettingsRequestCount) {
        if (openSettingsRequestCount > 0) {
            isDrawerOpen = false
            isEditMode = false
            isSettingsOpen = true
        }
    }

    // Active folder modal
    var openHomeFolderId by remember { mutableStateOf<String?>(null) }
    var openDrawerFolderId by remember { mutableStateOf<String?>(null) }

    // Root-level drag state
    var activeDrag by remember { mutableStateOf<DragPayload?>(null) }
    var dragPointerX by remember { mutableFloatStateOf(0f) }
    var dragPointerY by remember { mutableFloatStateOf(0f) }
    var dropZones by remember { mutableStateOf(HomeDropZones()) }

    val allAppsByKey = remember(allApps) { allApps.associateBy { it.componentKey } }

    fun reloadApps(overrides: Map<String, String> = categoryOverrides) {
        scope.launch {
            val loaded = appLoader.loadApps(overrides)
            allApps = loaded
            hasWorkProfile = appLoader.hasWorkProfile()
            isWorkQuiet = appLoader.isWorkProfileQuiet()
        }
    }

    // Initial load & first-launch dock auto-detection
    LaunchedEffect(Unit) {
        val persisted = repository.loadState()
        settings = persisted.settings
        workspaceItems = persisted.workspaceItems
        dockEntries = persisted.dockEntries
        drawerFolders = persisted.drawerFolders
        categoryOverrides = persisted.categoryOverrides
        isLightWallpaper = SystemActions.isWallpaperLight(context)

        val loadedApps = appLoader.loadApps(persisted.categoryOverrides)
        allApps = loadedApps
        hasWorkProfile = appLoader.hasWorkProfile()
        isWorkQuiet = appLoader.isWorkProfileQuiet()

        if (!persisted.dockInitialized && loadedApps.isNotEmpty()) {
            val detected = appLoader.detectDefaultDockApps(loadedApps)
            val entries = (0 until DOCK_SLOTS).map { slot ->
                val app = detected.getOrNull(slot)
                DockEntry(
                    slot = slot,
                    item = app?.let {
                        WorkspaceItem.AppItem(
                            id = UUID.randomUUID().toString(),
                            column = slot,
                            row = GRID_ROWS,
                            componentKey = it.componentKey,
                        )
                    },
                )
            }
            dockEntries = entries
            repository.saveDockEntries(entries, initialized = true)
        }
    }

    // Dynamic package add/remove listener
    DisposableEffect(Unit) {
        appLoader.registerCallback { reloadApps() }
        onDispose { appLoader.unregisterCallback() }
    }

    fun updateSettings(next: LauncherSettings) {
        settings = next
        scope.launch { repository.saveSettings(next) }
    }

    fun saveWorkspace(next: List<WorkspaceItem>) {
        workspaceItems = next
        scope.launch { repository.saveWorkspaceItems(next) }
    }

    fun saveDock(next: List<DockEntry>) {
        dockEntries = next
        scope.launch { repository.saveDockEntries(next, initialized = true) }
    }

    fun saveDrawerFolders(next: List<DrawerFolder>) {
        drawerFolders = next
        scope.launch { repository.saveDrawerFolders(next) }
    }

    fun mergeIntoFolder(existing: WorkspaceItem, incomingKey: String, col: Int, row: Int): WorkspaceItem.FolderItem {
        return when (existing) {
            is WorkspaceItem.AppItem -> WorkspaceItem.FolderItem(
                id = UUID.randomUUID().toString(),
                column = col,
                row = row,
                title = "Folder",
                appKeys = listOf(existing.componentKey, incomingKey).distinct(),
            )
            is WorkspaceItem.FolderItem -> existing.copy(
                appKeys = (existing.appKeys + incomingKey).distinct(),
            )
        }
    }

    fun toWorkspaceItem(payload: DragPayload, col: Int, row: Int): WorkspaceItem? {
        return when {
            payload.app != null -> WorkspaceItem.AppItem(UUID.randomUUID().toString(), col, row, payload.app.componentKey)
            payload.workspaceItem is WorkspaceItem.AppItem -> payload.workspaceItem.copy(column = col, row = row)
            payload.workspaceItem is WorkspaceItem.FolderItem -> payload.workspaceItem.copy(column = col, row = row)
            payload.drawerFolder != null -> WorkspaceItem.FolderItem(
                id = UUID.randomUUID().toString(),
                column = col,
                row = row,
                title = payload.drawerFolder.title,
                appKeys = payload.drawerFolder.appKeys,
            )
            else -> null
        }
    }

    fun handleDrop() {
        val drag = activeDrag ?: return
        val px = dragPointerX
        val py = dragPointerY
        activeDrag = null

        val inDock = dropZones.dockRect.contains(Offset(px, py)) && dropZones.dockSlotWidthPx > 0f
        val inGrid = dropZones.gridRect.contains(Offset(px, py)) && dropZones.cellWidthPx > 0f && dropZones.cellHeightPx > 0f

        if (inDock) {
            val targetSlot = ((px - dropZones.dockRect.left) / dropZones.dockSlotWidthPx)
                .toInt().coerceIn(0, DOCK_SLOTS - 1)
            val newItem = toWorkspaceItem(drag, targetSlot, GRID_ROWS) ?: return

            val nextDock = dockEntries.toMutableList()
            var nextWorkspace = workspaceItems

            when (val src = drag.source) {
                is DragSource.HomeGrid -> {
                    nextWorkspace = workspaceItems.filterNot { it.id == src.itemId }
                }
                is DragSource.Dock -> {
                    if (src.slot == targetSlot) return
                    val idxSrc = nextDock.indexOfFirst { it.slot == src.slot }
                    val existingTarget = nextDock.firstOrNull { it.slot == targetSlot }?.item
                    if (idxSrc >= 0) nextDock[idxSrc] = DockEntry(src.slot, existingTarget)
                    val idxDst = nextDock.indexOfFirst { it.slot == targetSlot }
                    if (idxDst >= 0) nextDock[idxDst] = DockEntry(targetSlot, newItem)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    saveDock(nextDock)
                    return
                }
                else -> Unit
            }

            val idxDst = nextDock.indexOfFirst { it.slot == targetSlot }
            val existing = if (idxDst >= 0) nextDock[idxDst].item else null
            val placed: WorkspaceItem = if (existing != null && newItem is WorkspaceItem.AppItem) {
                mergeIntoFolder(existing, newItem.componentKey, targetSlot, GRID_ROWS)
            } else {
                newItem
            }
            if (idxDst >= 0) nextDock[idxDst] = DockEntry(targetSlot, placed)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            saveDock(nextDock)
            if (nextWorkspace !== workspaceItems) saveWorkspace(nextWorkspace)
            return
        }

        if (inGrid) {
            val targetCol = ((px - dropZones.gridRect.left) / dropZones.cellWidthPx).toInt().coerceIn(0, GRID_COLUMNS - 1)
            val targetRow = ((py - dropZones.gridRect.top) / dropZones.cellHeightPx).toInt().coerceIn(0, GRID_ROWS - 1)

            // Disallow dropping onto the Clock Widget bounds
            if (settings.clockBounds.contains(targetCol, targetRow)) {
                return
            }

            val newItem = toWorkspaceItem(drag, targetCol, targetRow) ?: return
            val nextWorkspace = workspaceItems.toMutableList()
            var nextDock = dockEntries

            when (val src = drag.source) {
                is DragSource.HomeGrid -> nextWorkspace.removeAll { it.id == src.itemId }
                is DragSource.Dock -> {
                    nextDock = dockEntries.map { if (it.slot == src.slot) DockEntry(it.slot, null) else it }
                }
                else -> Unit
            }

            val occupiedIdx = nextWorkspace.indexOfFirst { it.column == targetCol && it.row == targetRow }
            if (occupiedIdx >= 0 && newItem is WorkspaceItem.AppItem) {
                val existing = nextWorkspace[occupiedIdx]
                nextWorkspace[occupiedIdx] = mergeIntoFolder(existing, newItem.componentKey, targetCol, targetRow)
            } else if (occupiedIdx < 0) {
                nextWorkspace.add(newItem)
            } else {
                // Find nearest unoccupied cell outside clock bounds
                val free = findNearestFreeCell(targetCol, targetRow, settings.clockBounds, nextWorkspace)
                if (free != null) {
                    val moved = when (newItem) {
                        is WorkspaceItem.AppItem -> newItem.copy(column = free.first, row = free.second)
                        is WorkspaceItem.FolderItem -> newItem.copy(column = free.first, row = free.second)
                    }
                    nextWorkspace.add(moved)
                }
            }
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            saveWorkspace(nextWorkspace)
            if (nextDock !== dockEntries) saveDock(nextDock)
        }
    }

    // Hardware back handling
    BackHandler(enabled = isSettingsOpen || openHomeFolderId != null || openDrawerFolderId != null || isDrawerOpen || isEditMode) {
        when {
            openHomeFolderId != null -> openHomeFolderId = null
            openDrawerFolderId != null -> openDrawerFolderId = null
            isSettingsOpen -> isSettingsOpen = false
            isDrawerOpen -> isDrawerOpen = false
            isEditMode -> isEditMode = false
        }
    }

    val openHomeFolder = remember(openHomeFolderId, workspaceItems) {
        workspaceItems.filterIsInstance<WorkspaceItem.FolderItem>().firstOrNull { it.id == openHomeFolderId }
    }
    val openDrawerFolder = remember(openDrawerFolderId, drawerFolders, allApps) {
        if (openDrawerFolderId == "__work_profile_folder__") {
            DrawerFolder("__work_profile_folder__", "Work", allApps.filter { it.isWorkProfile }.map { it.componentKey })
        } else {
            drawerFolders.firstOrNull { it.id == openDrawerFolderId }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
            settings = settings,
            workspaceItems = workspaceItems,
            dockEntries = dockEntries,
            allAppsByKey = allAppsByKey,
            isLightWallpaper = isLightWallpaper,
            isEditMode = isEditMode,
            activeDrag = activeDrag,
            dragPointerX = dragPointerX,
            dragPointerY = dragPointerY,
            dropZones = dropZones,
            onGridPositioned = { rect, cellW, cellH ->
                dropZones = dropZones.copy(gridRect = rect, cellWidthPx = cellW, cellHeightPx = cellH)
            },
            onDockPositioned = { rect, slotW ->
                dropZones = dropZones.copy(dockRect = rect, dockSlotWidthPx = slotW)
            },
            getIcon = { appLoader.getCachedIcon(it.iconKey) ?: appLoader.loadIconFallback(it) },
            onAppClick = { appLoader.launchApp(it) },
            onFolderClick = { openHomeFolderId = it.id },
            onClockBoundsChanged = { bounds -> updateSettings(settings.copy(clockBounds = bounds.clamped())) },
            onEnterEditMode = { isEditMode = true },
            onExitEditMode = { isEditMode = false },
            onOpenDrawer = { isDrawerOpen = true },
            onSwipeDownNotifications = { SystemActions.expandNotificationShade(context) },
            onDoubleTapLock = {
                if (!SystemActions.tryLockScreen(context)) {
                    showLockPermissionDialog = true
                }
            },
            onOpenSettings = {
                isEditMode = false
                isSettingsOpen = true
            },
            onOpenWallpaperPicker = { SystemActions.openWallpaperPicker(context) },
            onOpenClockApp = {
                val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            },
            onStartDrag = { payload ->
                activeDrag = payload
                dragPointerX = payload.startX
                dragPointerY = payload.startY
            },
            onUpdateDrag = { dx, dy ->
                dragPointerX += dx
                dragPointerY += dy
            },
            onEndDrag = { handleDrop() },
        )

        AppDrawer(
            visible = isDrawerOpen,
            allApps = allApps,
            allAppsByKey = allAppsByKey,
            drawerFolders = drawerFolders,
            settings = settings,
            hasWorkProfile = hasWorkProfile,
            isWorkQuiet = isWorkQuiet,
            getIcon = { appLoader.getCachedIcon(it.iconKey) ?: appLoader.loadIconFallback(it) },
            onAppClick = {
                isDrawerOpen = false
                appLoader.launchApp(it)
            },
            onFolderClick = { openDrawerFolderId = it.id },
            onStartDragOut = { payload ->
                // Auto-dismiss drawer so user can drop straight onto Home Screen or Dock
                isDrawerOpen = false
                activeDrag = payload
                dragPointerX = payload.startX
                dragPointerY = payload.startY
            },
            onUpdateDrag = { dx, dy ->
                dragPointerX += dx
                dragPointerY += dy
            },
            onEndDrag = { handleDrop() },
            onToggleWorkQuiet = { quiet ->
                appLoader.setWorkProfileQuiet(quiet)
                isWorkQuiet = quiet
                reloadApps()
            },
            onOpenSettings = {
                isDrawerOpen = false
                isSettingsOpen = true
            },
            onKeepCategoryMode = {
                updateSettings(settings.copy(categoryOnboardingCompleted = true, drawerLayoutMode = DrawerLayoutMode.CATEGORY))
            },
            onSwitchDrawerMode = { mode ->
                updateSettings(settings.copy(categoryOnboardingCompleted = true, drawerLayoutMode = mode))
            },
            onClose = { isDrawerOpen = false },
        )

        // Home Folder Modal
        FolderOverlay(
            visible = openHomeFolder != null,
            title = openHomeFolder?.title ?: "Folder",
            apps = openHomeFolder?.appKeys?.mapNotNull { allAppsByKey[it] }.orEmpty(),
            getIcon = { appLoader.getCachedIcon(it.iconKey) ?: appLoader.loadIconFallback(it) },
            onTitleChanged = { newTitle ->
                val f = openHomeFolder ?: return@FolderOverlay
                saveWorkspace(workspaceItems.map { if (it.id == f.id && it is WorkspaceItem.FolderItem) it.copy(title = newTitle) else it })
            },
            onAppClick = { appLoader.launchApp(it) },
            onRemoveAppFromFolder = { app ->
                val f = openHomeFolder ?: return@FolderOverlay
                val remaining = f.appKeys.filterNot { it == app.componentKey }
                val updated = if (remaining.size <= 1) {
                    val lastKey = remaining.firstOrNull()
                    if (lastKey != null) {
                        workspaceItems.map {
                            if (it.id == f.id) WorkspaceItem.AppItem(UUID.randomUUID().toString(), f.column, f.row, lastKey) else it
                        }
                    } else {
                        workspaceItems.filterNot { it.id == f.id }
                    }
                } else {
                    workspaceItems.map {
                        if (it.id == f.id && it is WorkspaceItem.FolderItem) it.copy(appKeys = remaining) else it
                    }
                }
                saveWorkspace(updated)
                if (remaining.size <= 1) openHomeFolderId = null
            },
            onDismiss = { openHomeFolderId = null },
        )

        // Drawer Folder Modal
        FolderOverlay(
            visible = openDrawerFolder != null,
            title = openDrawerFolder?.title ?: "Folder",
            apps = openDrawerFolder?.appKeys?.mapNotNull { allAppsByKey[it] }.orEmpty(),
            getIcon = { appLoader.getCachedIcon(it.iconKey) ?: appLoader.loadIconFallback(it) },
            onTitleChanged = { newTitle ->
                val f = openDrawerFolder ?: return@FolderOverlay
                if (f.id == "__work_profile_folder__") return@FolderOverlay
                saveDrawerFolders(drawerFolders.map { if (it.id == f.id) it.copy(title = newTitle) else it })
            },
            onAppClick = {
                openDrawerFolderId = null
                isDrawerOpen = false
                appLoader.launchApp(it)
            },
            onRemoveAppFromFolder = { app ->
                val f = openDrawerFolder ?: return@FolderOverlay
                if (f.id == "__work_profile_folder__") return@FolderOverlay
                val remaining = f.appKeys.filterNot { it == app.componentKey }
                saveDrawerFolders(
                    if (remaining.isEmpty()) drawerFolders.filterNot { it.id == f.id }
                    else drawerFolders.map { if (it.id == f.id) it.copy(appKeys = remaining) else it }
                )
                if (remaining.isEmpty()) openDrawerFolderId = null
            },
            onDismiss = { openDrawerFolderId = null },
        )

        // Settings Screen
        if (isSettingsOpen) {
            SettingsScreen(
                settings = settings,
                isDefaultLauncher = SystemActions.isDefaultLauncher(context),
                isLockPermissionGranted = SystemActions.isLockPermissionGranted(context),
                onUpdateSettings = ::updateSettings,
                onOpenWallpaperPicker = { SystemActions.openWallpaperPicker(context) },
                onOpenLockAccessibility = { SystemActions.openAccessibilitySettings(context) },
                onRequestDeviceAdmin = { SystemActions.requestDeviceAdmin(context) },
                onRequestDefaultLauncher = { SystemActions.requestDefaultLauncher(context) },
                onResetClockBounds = { updateSettings(settings.copy(clockBounds = GridBounds(0, 0, 5, 4))) },
                onBack = { isSettingsOpen = false },
            )
        }

        // Root-level GPU-accelerated Drag Overlay
        DragOverlay(
            payload = activeDrag,
            pointerX = dragPointerX,
            pointerY = dragPointerY,
            allAppsByKey = allAppsByKey,
            getIcon = { appLoader.getCachedIcon(it.iconKey) ?: appLoader.loadIconFallback(it) },
        )

        // One-tap lock permission prompt
        if (showLockPermissionDialog) {
            AlertDialog(
                onDismissRequest = { showLockPermissionDialog = false },
                title = { Text("Enable Double-Tap to Lock") },
                text = {
                    Text("To lock the screen on double-tap while keeping biometric unlock working, enable Apex Launcher Screen Lock in Accessibility Settings (or use Device Admin as a fallback).")
                },
                confirmButton = {
                    TextButton(onClick = {
                        showLockPermissionDialog = false
                        SystemActions.openAccessibilitySettings(context)
                    }) {
                        Text("Open Accessibility")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showLockPermissionDialog = false
                        SystemActions.requestDeviceAdmin(context)
                    }) {
                        Text("Device Admin")
                    }
                },
            )
        }
    }
}

private fun findNearestFreeCell(
    col: Int,
    row: Int,
    clockBounds: GridBounds,
    items: List<WorkspaceItem>,
): Pair<Int, Int>? {
    val occupied = items.map { it.column to it.row }.toSet()
    for (r in row until GRID_ROWS) {
        for (c in 0 until GRID_COLUMNS) {
            if (!clockBounds.contains(c, r) && (c to r) !in occupied) return c to r
        }
    }
    for (r in 0 until row) {
        for (c in 0 until GRID_COLUMNS) {
            if (!clockBounds.contains(c, r) && (c to r) !in occupied) return c to r
        }
    }
    return null
}
