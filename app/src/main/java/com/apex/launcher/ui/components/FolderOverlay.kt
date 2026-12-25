package com.apex.launcher.ui.components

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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.apex.launcher.model.AppInfo
import com.apex.launcher.model.FolderSortOrder
import com.apex.launcher.ui.theme.ApexColors

/**
 * Uniform, bottom-aligned, truly immersive Folder Overlay used for:
 * - Home Screen folders
 * - App Drawer custom folders
 * - Windows 11 Category cards
 *
 * Features:
 * - Deepened scrim (`Color.Black.copy(alpha = 0.80f)`) + frosted dark card
 *   (`Color(0xFF141820).copy(alpha = 0.96f)`) paired with real-time blur on parent
 * - Bottom-anchored panel (`16.dp` horizontal & bottom margin, up to ~68% screen height)
 * - 3-dot overflow menu (`MoreVert`): Add apps (searchable picker), Sort (A-Z / Z-A / Custom), Rename folder
 */
@Composable
fun FolderOverlay(
    visible: Boolean,
    title: String,
    apps: List<AppInfo>,
    allApps: List<AppInfo> = apps,
    folderColumns: Int = 4,
    iconScalePercent: Int = 115,
    showLabels: Boolean = true,
    twoLineLabels: Boolean = false,
    labelSizeSp: Int = 12,
    labelColor: Color = ApexColors.TextPrimary,
    sortOrder: FolderSortOrder = FolderSortOrder.ALPHABETICAL,
    isWorkFolder: Boolean = false,
    isWorkQuiet: Boolean = false,
    onToggleWorkQuiet: ((Boolean) -> Unit)? = null,
    getIcon: (AppInfo) -> ImageBitmap?,
    onTitleChanged: (String) -> Unit,
    onSortOrderChanged: (FolderSortOrder) -> Unit = {},
    onAppsUpdated: (Set<String>) -> Unit = {},
    onAppClick: (AppInfo) -> Unit,
    onRemoveAppFromFolder: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxPanelHeight = (screenHeightDp * 0.68f).dp

    var menuExpanded by remember { mutableStateOf(false) }
    var showSortSubmenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddAppsPicker by remember { mutableStateOf(false) }
    var renameDraft by remember(title, visible) { mutableStateOf(title) }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
        label = "folderSwipeOffset",
    )

    val swipeDownNested = remember {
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
                if (dragOffsetY > 130f || (dragOffsetY > 50f && available.y > 850f)) {
                    dragOffsetY = 0f
                    onDismiss()
                } else {
                    dragOffsetY = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val sortedApps = remember(apps, sortOrder) {
        when (sortOrder) {
            FolderSortOrder.ALPHABETICAL -> apps.sortedBy { it.label.lowercase() }
            FolderSortOrder.REVERSE_ALPHA -> apps.sortedByDescending { it.label.lowercase() }
            FolderSortOrder.CUSTOM -> apps
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f)),
        exit = fadeOut(animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 750f),
                ) + fadeOut(),
            ) {
                // Borderless, full edge-to-edge open folder (no card border, no side margins, no rounded box)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .heightIn(min = 260.dp, max = (screenHeightDp * 0.82f).dp)
                        .graphicsLayer {
                            translationY = animatedOffsetY
                        }
                        .nestedScroll(swipeDownNested)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, dy ->
                                    if (dy > 0f || dragOffsetY > 0f) {
                                        dragOffsetY = (dragOffsetY + dy).coerceAtLeast(0f)
                                    }
                                },
                                onDragEnd = {
                                    if (dragOffsetY > 120f) {
                                        dragOffsetY = 0f
                                        onDismiss()
                                    } else {
                                        dragOffsetY = 0f
                                    }
                                },
                                onDragCancel = { dragOffsetY = 0f },
                            )
                        },
                ) {
                    // Top-right action bar (3-dot ⋮ menu + optional Work Profile toggle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isWorkFolder && onToggleWorkQuiet != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Work,
                                    contentDescription = null,
                                    tint = ApexColors.Accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = !isWorkQuiet,
                                    onCheckedChange = { active -> onToggleWorkQuiet(!active) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF06202F),
                                        checkedTrackColor = ApexColors.Accent,
                                    ),
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = {
                                showSortSubmenu = false
                                menuExpanded = true
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Folder options",
                                    tint = ApexColors.TextPrimary,
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = {
                                    menuExpanded = false
                                    showSortSubmenu = false
                                },
                            ) {
                                if (!showSortSubmenu) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                        text = { Text("Add apps") },
                                        onClick = {
                                            menuExpanded = false
                                            showAddAppsPicker = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.SortByAlpha, contentDescription = null) },
                                        text = { Text("Sort (${sortOrder.label})") },
                                        onClick = { showSortSubmenu = true },
                                    )
                                    if (!isWorkFolder) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                            text = { Text("Rename folder") },
                                            onClick = {
                                                menuExpanded = false
                                                renameDraft = title
                                                showRenameDialog = true
                                            },
                                        )
                                    }
                                } else {
                                    FolderSortOrder.entries.forEach { order ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (order == sortOrder) "✓ ${order.label}" else order.label,
                                                    fontWeight = if (order == sortOrder) FontWeight.SemiBold else FontWeight.Normal,
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                showSortSubmenu = false
                                                onSortOrderChanged(order)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Large centered folder/category title
                    Text(
                        text = title,
                        color = ApexColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isWorkFolder) {
                                renameDraft = title
                                showRenameDialog = true
                            }
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                    )

                    // Full-width edge-to-edge horizontal divider line
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        thickness = 1.dp,
                        color = Color(0x38FFFFFF),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val scaledIconDp = (52f * (iconScalePercent / 100f)).coerceIn(36f, 72f).dp

                    if (sortedApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No apps yet — tap ⋮ → Add apps",
                                color = ApexColors.TextSecondary,
                                fontSize = 13.5.sp,
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(folderColumns.coerceIn(3, 6)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(sortedApps, key = { it.componentKey }) { app ->
                                Box(
                                    modifier = Modifier.pointerInput(app.componentKey) {
                                        detectTapGestures(
                                            onTap = {
                                                onDismiss()
                                                onAppClick(app)
                                            },
                                            onLongPress = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRemoveAppFromFolder(app)
                                            },
                                        )
                                    },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LabeledAppIcon(
                                        app = app,
                                        iconBitmap = getIcon(app),
                                        showLabel = showLabels,
                                        twoLineLabels = twoLineLabels,
                                        labelSizeSp = labelSizeSp,
                                        labelColor = labelColor,
                                        iconSize = scaledIconDp,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }
    }

    // Rename dialog
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Folder") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = renameDraft.trim()
                    if (trimmed.isNotEmpty()) onTitleChanged(trimmed)
                    showRenameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Searchable Multi-Select Add Apps Picker Sheet
    if (showAddAppsPicker) {
        var search by remember { mutableStateOf("") }
        var selected by remember(apps, visible) {
            mutableStateOf(apps.map { it.componentKey }.toSet())
        }
        val filtered = remember(allApps, search) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) allApps.sortedBy { it.label.lowercase() }
            else allApps.filter { it.label.lowercase().contains(q) }.sortedBy { it.label.lowercase() }
        }

        Dialog(onDismissRequest = { showAddAppsPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF141820))
                    .border(1.dp, ApexColors.Hairline, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Add apps to $title",
                    color = ApexColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search apps…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(filtered, key = { it.componentKey }) { app ->
                        val checked = app.componentKey in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - app.componentKey else selected + app.componentKey
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    selected = if (on) selected + app.componentKey else selected - app.componentKey
                                },
                            )
                            CircularAppBadge(app = app, iconBitmap = getIcon(app), size = 32.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = app.label,
                                color = ApexColors.TextPrimary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { showAddAppsPicker = false }) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            onAppsUpdated(selected)
                            showAddAppsPicker = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                    ) {
                        Text("Done", color = Color(0xFF06202F), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
