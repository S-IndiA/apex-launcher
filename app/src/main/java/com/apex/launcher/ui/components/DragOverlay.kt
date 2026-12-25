package com.apex.launcher.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.apex.launcher.model.AppInfo
import com.apex.launcher.model.DragPayload
import com.apex.launcher.model.WorkspaceItem

/**
 * Root-level GPU-accelerated drag overlay so icons never clip when moving
 * between the App Drawer, Home Screen 5x8 grid, and the 5-slot Dock.
 */
@Composable
fun DragOverlay(
    payload: DragPayload?,
    pointerX: Float,
    pointerY: Float,
    allAppsByKey: Map<String, AppInfo>,
    getIcon: (AppInfo) -> ImageBitmap?,
) {
    if (payload == null) return
    val density = LocalDensity.current
    val iconDp = 56.dp
    val halfPx = with(density) { (iconDp / 2).toPx() }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .size(iconDp)
                .graphicsLayer {
                    translationX = pointerX - halfPx
                    translationY = pointerY - halfPx
                    scaleX = 1.15f
                    scaleY = 1.15f
                    alpha = 0.96f
                }
                .shadow(16.dp, CircleShape, clip = false),
        ) {
            when {
                payload.app != null -> {
                    CircularAppBadge(
                        app = payload.app,
                        iconBitmap = getIcon(payload.app),
                        size = iconDp,
                    )
                }
                payload.workspaceItem is WorkspaceItem.AppItem -> {
                    val app = allAppsByKey[payload.workspaceItem.componentKey]
                    if (app != null) {
                        CircularAppBadge(
                            app = app,
                            iconBitmap = getIcon(app),
                            size = iconDp,
                        )
                    }
                }
                payload.workspaceItem is WorkspaceItem.FolderItem -> {
                    val folderApps = payload.workspaceItem.appKeys.mapNotNull { allAppsByKey[it] }
                    CircularFolderBadge(
                        apps = folderApps,
                        getIcon = getIcon,
                        size = iconDp,
                    )
                }
                payload.drawerFolder != null -> {
                    val folderApps = payload.drawerFolder.appKeys.mapNotNull { allAppsByKey[it] }
                    CircularFolderBadge(
                        apps = folderApps,
                        getIcon = getIcon,
                        size = iconDp,
                    )
                }
            }
        }
    }
}
