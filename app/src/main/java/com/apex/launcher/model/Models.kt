package com.apex.launcher.model

import androidx.compose.runtime.Immutable

const val GRID_COLUMNS = 5
const val GRID_ROWS = 8
const val DOCK_SLOTS = 5
const val CLOCK_MIN_COLS = 2
const val CLOCK_MIN_ROWS = 1
const val CLOCK_MAX_COLS = 5
const val CLOCK_MAX_ROWS = 6

@Immutable
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val userSerialNumber: Long,
    val isWorkProfile: Boolean,
    val isQuiet: Boolean = false,
    val category: String = "Other",
    val iconKey: String = "$packageName/$activityName#$userSerialNumber",
    val componentKey: String = "$packageName/$activityName#$userSerialNumber",
)

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String,
)

@Immutable
data class GridBounds(
    val column: Int = 0,
    val row: Int = 0,
    val colSpan: Int = 5,
    val rowSpan: Int = 4,
) {
    fun contains(col: Int, r: Int): Boolean {
        return col in column until (column + colSpan) && r in row until (row + rowSpan)
    }

    fun clamped(): GridBounds {
        val cSpan = colSpan.coerceIn(CLOCK_MIN_COLS, CLOCK_MAX_COLS)
        val rSpan = rowSpan.coerceIn(CLOCK_MIN_ROWS, CLOCK_MAX_ROWS)
        val c = column.coerceIn(0, GRID_COLUMNS - cSpan)
        val r = row.coerceIn(0, GRID_ROWS - rSpan)
        return GridBounds(c, r, cSpan, rSpan)
    }
}

sealed interface WorkspaceItem {
    val id: String
    val column: Int
    val row: Int

    @Immutable
    data class AppItem(
        override val id: String,
        override val column: Int,
        override val row: Int,
        val componentKey: String,
    ) : WorkspaceItem

    @Immutable
    data class FolderItem(
        override val id: String,
        override val column: Int,
        override val row: Int,
        val title: String,
        val appKeys: List<String>,
    ) : WorkspaceItem
}

@Immutable
data class DrawerFolder(
    val id: String,
    val title: String,
    val appKeys: List<String>,
)

@Immutable
data class DockEntry(
    val slot: Int,
    val item: WorkspaceItem? = null,
)

enum class DrawerLayoutMode(val label: String) {
    CATEGORY("Category"),
    VERTICAL("Vertical"),
    PAGED("Paged"),
}

enum class CategorySortOrder(val label: String) {
    ALPHABETICAL("A–Z"),
    CUSTOM("Custom"),
}

enum class FolderSortOrder(val label: String) {
    ALPHABETICAL("A–Z"),
    REVERSE_ALPHA("Z–A"),
    CUSTOM("Custom"),
}

enum class TabAlignment(val label: String) {
    BOTTOM("Bottom"),
    TOP("Top"),
    LEFT("Left"),
    RIGHT("Right"),
}

enum class WorkProfileLayout(val label: String) {
    TABS("Tabs"),
    FOLDER("Folder"),
    START("Start"),
    END("End"),
    UNIFIED("Unified"),
}

enum class ClockStyle(val label: String) {
    MINIMAL("Minimal"),
    BOLD("Bold"),
    STACKED("Stacked"),
}

enum class ClockContrastMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class LabelColorMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark"),
    CUSTOM("Custom"),
}

@Immutable
data class SurfaceAppearanceConfig(
    val iconScalePercent: Int = 115, // 75..135 in 5% steps
    val showLabels: Boolean = true,
    val twoLineLabels: Boolean = false,
    val labelSizeSp: Int = 12, // 10..16 in 1sp steps
    val labelColorMode: LabelColorMode = LabelColorMode.AUTO,
    val customLabelColorArgb: Long = 0xFFF8FAFC,
)

@Immutable
data class LauncherSettings(
    val drawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.CATEGORY,
    val categoryGridColumns: Int = 2,
    val categorySortOrder: CategorySortOrder = CategorySortOrder.ALPHABETICAL,
    val customCategoryOrder: List<String> = emptyList(),
    val customCategories: List<String> = emptyList(),
    val categoryRenames: Map<String, String> = emptyMap(),
    val hiddenCategories: List<String> = emptyList(),
    val tabAlignment: TabAlignment = TabAlignment.BOTTOM,
    val quickKeyboard: Boolean = false,
    val workProfileLayout: WorkProfileLayout = WorkProfileLayout.TABS,
    val clockStyle: ClockStyle = ClockStyle.STACKED,
    val clockContrastMode: ClockContrastMode = ClockContrastMode.AUTO,
    val clockBounds: GridBounds = GridBounds(0, 0, 5, 4),
    val categoryOnboardingCompleted: Boolean = false,
    val use24HourClock: Boolean = false,
    val showAppLabelsOnHome: Boolean = true,
    val doubleTapToLockEnabled: Boolean = true,
    val swipeDownNotificationsEnabled: Boolean = true,
    val selectedIconPack: String = "", // "" = System Default (Stock)
    val iconScalePercent: Int = 115, // 75..135 in 5% steps
    val twoLineLabels: Boolean = false,
    val labelSizeSp: Int = 12, // 10..16
    val labelColorMode: LabelColorMode = LabelColorMode.AUTO,
    val customLabelColorArgb: Long = 0xFFF8FAFC,
    val homeColumns: Int = GRID_COLUMNS, // 4..6
    val homeRows: Int = GRID_ROWS, // 6..10
    val drawerColumns: Int = GRID_COLUMNS, // 4..6
    val drawerRows: Int = GRID_ROWS, // 5..10
    val folderColumns: Int = 4, // 3..6
    val dockColumns: Int = DOCK_SLOTS, // 3..6
    val homeAppearance: SurfaceAppearanceConfig = SurfaceAppearanceConfig(showLabels = true),
    val dockAppearance: SurfaceAppearanceConfig = SurfaceAppearanceConfig(showLabels = false),
    val folderAppearance: SurfaceAppearanceConfig = SurfaceAppearanceConfig(showLabels = true),
    val drawerAppearance: SurfaceAppearanceConfig = SurfaceAppearanceConfig(showLabels = true),
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckMs: Long = 0L,
)

@Immutable
data class DragPayload(
    val source: DragSource,
    val app: AppInfo? = null,
    val workspaceItem: WorkspaceItem? = null,
    val drawerFolder: DrawerFolder? = null,
    val startX: Float = 0f,
    val startY: Float = 0f,
)

sealed interface DragSource {
    data object AppDrawer : DragSource
    data class HomeGrid(val itemId: String, val column: Int, val row: Int) : DragSource
    data class Dock(val slot: Int, val itemId: String) : DragSource
    data class FolderModal(val folderId: String, val isDrawerFolder: Boolean) : DragSource
}
