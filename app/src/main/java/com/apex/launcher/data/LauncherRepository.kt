package com.apex.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.apex.launcher.model.CategorySortOrder
import com.apex.launcher.model.ClockContrastMode
import com.apex.launcher.model.ClockStyle
import com.apex.launcher.model.DOCK_SLOTS
import com.apex.launcher.model.DockEntry
import com.apex.launcher.model.DrawerFolder
import com.apex.launcher.model.DrawerLayoutMode
import com.apex.launcher.model.FolderSortOrder
import com.apex.launcher.model.GridBounds
import com.apex.launcher.model.LabelColorMode
import com.apex.launcher.model.LauncherSettings
import com.apex.launcher.model.SurfaceAppearanceConfig
import com.apex.launcher.model.TabAlignment
import com.apex.launcher.model.WorkProfileLayout
import com.apex.launcher.model.WorkspaceItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.apexDataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_launcher_prefs")

class LauncherRepository(private val context: Context) {

    private object Keys {
        val DRAWER_MODE = stringPreferencesKey("drawer_mode")
        val CATEGORY_GRID_COLS = intPreferencesKey("category_grid_cols")
        val CATEGORY_SORT_ORDER = stringPreferencesKey("category_sort_order")
        val CUSTOM_CATEGORY_ORDER_JSON = stringPreferencesKey("custom_category_order_json")
        val CUSTOM_CATEGORIES_JSON = stringPreferencesKey("custom_categories_json")
        val CATEGORY_RENAMES_JSON = stringPreferencesKey("category_renames_json")
        val HIDDEN_CATEGORIES_JSON = stringPreferencesKey("hidden_categories_json")
        val TAB_ALIGNMENT = stringPreferencesKey("tab_alignment")
        val QUICK_KEYBOARD = booleanPreferencesKey("quick_keyboard")
        val WORK_LAYOUT = stringPreferencesKey("work_layout")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_CONTRAST = stringPreferencesKey("clock_contrast")
        val CLOCK_COL = intPreferencesKey("clock_col")
        val CLOCK_ROW = intPreferencesKey("clock_row")
        val CLOCK_COL_SPAN = intPreferencesKey("clock_col_span")
        val CLOCK_ROW_SPAN = intPreferencesKey("clock_row_span")
        val ONBOARDING_DONE = booleanPreferencesKey("category_onboarding_done")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val SHOW_HOME_LABELS = booleanPreferencesKey("show_home_labels")
        val DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")
        val SWIPE_DOWN_NOTIF = booleanPreferencesKey("swipe_down_notif")
        val DOCK_INITIALIZED = booleanPreferencesKey("dock_initialized")
        val SELECTED_ICON_PACK = stringPreferencesKey("selected_icon_pack")
        val ICON_SCALE_PERCENT = intPreferencesKey("icon_scale_percent")
        val TWO_LINE_LABELS = booleanPreferencesKey("two_line_labels")
        val LABEL_SIZE_SP = intPreferencesKey("label_size_sp")
        val LABEL_COLOR_MODE = stringPreferencesKey("label_color_mode")
        val CUSTOM_LABEL_COLOR = longPreferencesKey("custom_label_color")
        val HOME_COLUMNS = intPreferencesKey("home_columns")
        val HOME_ROWS = intPreferencesKey("home_rows")
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val DRAWER_ROWS = intPreferencesKey("drawer_rows")
        val FOLDER_COLUMNS = intPreferencesKey("folder_columns")
        val DOCK_COLUMNS = intPreferencesKey("dock_columns")
        val HOME_APPEARANCE_JSON = stringPreferencesKey("home_appearance_json")
        val DOCK_APPEARANCE_JSON = stringPreferencesKey("dock_appearance_json")
        val FOLDER_APPEARANCE_JSON = stringPreferencesKey("folder_appearance_json")
        val DRAWER_APPEARANCE_JSON = stringPreferencesKey("drawer_appearance_json")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")

        val WORKSPACE_ITEMS_JSON = stringPreferencesKey("workspace_items_json")
        val DOCK_ITEMS_JSON = stringPreferencesKey("dock_items_json")
        val DRAWER_FOLDERS_JSON = stringPreferencesKey("drawer_folders_json")
        val CATEGORY_OVERRIDES_JSON = stringPreferencesKey("category_overrides_json")
        val PER_APP_ICON_OVERRIDES_JSON = stringPreferencesKey("per_app_icon_overrides_json")
        val FOLDER_SORT_ORDERS_JSON = stringPreferencesKey("folder_sort_orders_json")
    }

    data class PersistedState(
        val settings: LauncherSettings,
        val workspaceItems: List<WorkspaceItem>,
        val dockEntries: List<DockEntry>,
        val drawerFolders: List<DrawerFolder>,
        val categoryOverrides: Map<String, String>,
        val perAppIconOverrides: Map<String, String>,
        val folderSortOrders: Map<String, FolderSortOrder>,
        val dockInitialized: Boolean,
    )

    suspend fun loadState(): PersistedState = withContext(Dispatchers.IO) {
        val prefs = context.apexDataStore.data.first()
        val settings = LauncherSettings(
            drawerLayoutMode = prefs[Keys.DRAWER_MODE]?.let {
                runCatching { DrawerLayoutMode.valueOf(it) }.getOrNull()
            } ?: DrawerLayoutMode.CATEGORY,
            categoryGridColumns = (prefs[Keys.CATEGORY_GRID_COLS] ?: 2).coerceIn(2, 3),
            categorySortOrder = prefs[Keys.CATEGORY_SORT_ORDER]?.let {
                runCatching { CategorySortOrder.valueOf(it) }.getOrNull()
            } ?: CategorySortOrder.ALPHABETICAL,
            customCategoryOrder = decodeStringList(prefs[Keys.CUSTOM_CATEGORY_ORDER_JSON]),
            customCategories = decodeStringList(prefs[Keys.CUSTOM_CATEGORIES_JSON]),
            categoryRenames = decodeStringMap(prefs[Keys.CATEGORY_RENAMES_JSON]),
            hiddenCategories = decodeStringList(prefs[Keys.HIDDEN_CATEGORIES_JSON]),
            tabAlignment = prefs[Keys.TAB_ALIGNMENT]?.let {
                runCatching { TabAlignment.valueOf(it) }.getOrNull()
            } ?: TabAlignment.BOTTOM,
            quickKeyboard = prefs[Keys.QUICK_KEYBOARD] ?: false,
            workProfileLayout = prefs[Keys.WORK_LAYOUT]?.let {
                runCatching { WorkProfileLayout.valueOf(it) }.getOrNull()
            } ?: WorkProfileLayout.TABS,
            clockStyle = prefs[Keys.CLOCK_STYLE]?.let {
                runCatching { ClockStyle.valueOf(it) }.getOrNull()
            } ?: ClockStyle.STACKED,
            clockContrastMode = prefs[Keys.CLOCK_CONTRAST]?.let {
                runCatching { ClockContrastMode.valueOf(it) }.getOrNull()
            } ?: ClockContrastMode.AUTO,
            clockBounds = GridBounds(
                column = prefs[Keys.CLOCK_COL] ?: 0,
                row = prefs[Keys.CLOCK_ROW] ?: 0,
                colSpan = prefs[Keys.CLOCK_COL_SPAN] ?: 5,
                rowSpan = prefs[Keys.CLOCK_ROW_SPAN] ?: 4,
            ).clamped(),
            categoryOnboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            use24HourClock = prefs[Keys.CLOCK_24H] ?: false,
            showAppLabelsOnHome = prefs[Keys.SHOW_HOME_LABELS] ?: true,
            doubleTapToLockEnabled = prefs[Keys.DOUBLE_TAP_LOCK] ?: true,
            swipeDownNotificationsEnabled = prefs[Keys.SWIPE_DOWN_NOTIF] ?: true,
            selectedIconPack = prefs[Keys.SELECTED_ICON_PACK] ?: "",
            iconScalePercent = (prefs[Keys.ICON_SCALE_PERCENT] ?: 115).coerceIn(75, 135),
            twoLineLabels = prefs[Keys.TWO_LINE_LABELS] ?: false,
            labelSizeSp = (prefs[Keys.LABEL_SIZE_SP] ?: 12).coerceIn(10, 16),
            labelColorMode = prefs[Keys.LABEL_COLOR_MODE]?.let {
                runCatching { LabelColorMode.valueOf(it) }.getOrNull()
            } ?: LabelColorMode.AUTO,
            customLabelColorArgb = prefs[Keys.CUSTOM_LABEL_COLOR] ?: 0xFFF8FAFC,
            homeColumns = (prefs[Keys.HOME_COLUMNS] ?: 5).coerceIn(4, 6),
            homeRows = (prefs[Keys.HOME_ROWS] ?: 8).coerceIn(6, 10),
            drawerColumns = (prefs[Keys.DRAWER_COLUMNS] ?: 5).coerceIn(4, 6),
            drawerRows = (prefs[Keys.DRAWER_ROWS] ?: 8).coerceIn(5, 10),
            folderColumns = (prefs[Keys.FOLDER_COLUMNS] ?: 4).coerceIn(3, 6),
            dockColumns = (prefs[Keys.DOCK_COLUMNS] ?: 5).coerceIn(3, 6),
            homeAppearance = decodeSurface(prefs[Keys.HOME_APPEARANCE_JSON], SurfaceAppearanceConfig(showLabels = true)),
            dockAppearance = decodeSurface(prefs[Keys.DOCK_APPEARANCE_JSON], SurfaceAppearanceConfig(showLabels = false)),
            folderAppearance = decodeSurface(prefs[Keys.FOLDER_APPEARANCE_JSON], SurfaceAppearanceConfig(showLabels = true)),
            drawerAppearance = decodeSurface(prefs[Keys.DRAWER_APPEARANCE_JSON], SurfaceAppearanceConfig(showLabels = true)),
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
        )

        val workspaceItems = decodeWorkspaceItems(prefs[Keys.WORKSPACE_ITEMS_JSON])
        val dockEntries = decodeDockEntries(prefs[Keys.DOCK_ITEMS_JSON])
        val drawerFolders = decodeDrawerFolders(prefs[Keys.DRAWER_FOLDERS_JSON])
        val categoryOverrides = decodeStringMap(prefs[Keys.CATEGORY_OVERRIDES_JSON])
        val perAppIconOverrides = decodeStringMap(prefs[Keys.PER_APP_ICON_OVERRIDES_JSON])
        val folderSortOrders = decodeStringMap(prefs[Keys.FOLDER_SORT_ORDERS_JSON]).mapNotNull { (k, v) ->
            runCatching { k to FolderSortOrder.valueOf(v) }.getOrNull()
        }.toMap()
        val dockInitialized = prefs[Keys.DOCK_INITIALIZED] ?: false

        PersistedState(
            settings = settings,
            workspaceItems = workspaceItems,
            dockEntries = dockEntries,
            drawerFolders = drawerFolders,
            categoryOverrides = categoryOverrides,
            perAppIconOverrides = perAppIconOverrides,
            folderSortOrders = folderSortOrders,
            dockInitialized = dockInitialized,
        )
    }

    suspend fun saveSettings(settings: LauncherSettings) = withContext(Dispatchers.IO) {
        val bounds = settings.clockBounds.clamped()
        context.apexDataStore.edit { prefs ->
            prefs[Keys.DRAWER_MODE] = settings.drawerLayoutMode.name
            prefs[Keys.CATEGORY_GRID_COLS] = settings.categoryGridColumns.coerceIn(2, 3)
            prefs[Keys.CATEGORY_SORT_ORDER] = settings.categorySortOrder.name
            prefs[Keys.CUSTOM_CATEGORY_ORDER_JSON] = JSONArray(settings.customCategoryOrder).toString()
            prefs[Keys.CUSTOM_CATEGORIES_JSON] = JSONArray(settings.customCategories).toString()
            prefs[Keys.CATEGORY_RENAMES_JSON] = encodeStringMap(settings.categoryRenames)
            prefs[Keys.HIDDEN_CATEGORIES_JSON] = JSONArray(settings.hiddenCategories).toString()
            prefs[Keys.TAB_ALIGNMENT] = settings.tabAlignment.name
            prefs[Keys.QUICK_KEYBOARD] = settings.quickKeyboard
            prefs[Keys.WORK_LAYOUT] = settings.workProfileLayout.name
            prefs[Keys.CLOCK_STYLE] = settings.clockStyle.name
            prefs[Keys.CLOCK_CONTRAST] = settings.clockContrastMode.name
            prefs[Keys.CLOCK_COL] = bounds.column
            prefs[Keys.CLOCK_ROW] = bounds.row
            prefs[Keys.CLOCK_COL_SPAN] = bounds.colSpan
            prefs[Keys.CLOCK_ROW_SPAN] = bounds.rowSpan
            prefs[Keys.ONBOARDING_DONE] = settings.categoryOnboardingCompleted
            prefs[Keys.CLOCK_24H] = settings.use24HourClock
            prefs[Keys.SHOW_HOME_LABELS] = settings.showAppLabelsOnHome
            prefs[Keys.DOUBLE_TAP_LOCK] = settings.doubleTapToLockEnabled
            prefs[Keys.SWIPE_DOWN_NOTIF] = settings.swipeDownNotificationsEnabled
            prefs[Keys.SELECTED_ICON_PACK] = settings.selectedIconPack
            prefs[Keys.ICON_SCALE_PERCENT] = settings.iconScalePercent.coerceIn(75, 135)
            prefs[Keys.TWO_LINE_LABELS] = settings.twoLineLabels
            prefs[Keys.LABEL_SIZE_SP] = settings.labelSizeSp.coerceIn(10, 16)
            prefs[Keys.LABEL_COLOR_MODE] = settings.labelColorMode.name
            prefs[Keys.CUSTOM_LABEL_COLOR] = settings.customLabelColorArgb
            prefs[Keys.HOME_COLUMNS] = settings.homeColumns.coerceIn(4, 6)
            prefs[Keys.HOME_ROWS] = settings.homeRows.coerceIn(6, 10)
            prefs[Keys.DRAWER_COLUMNS] = settings.drawerColumns.coerceIn(4, 6)
            prefs[Keys.DRAWER_ROWS] = settings.drawerRows.coerceIn(5, 10)
            prefs[Keys.FOLDER_COLUMNS] = settings.folderColumns.coerceIn(3, 6)
            prefs[Keys.DOCK_COLUMNS] = settings.dockColumns.coerceIn(3, 6)
            prefs[Keys.HOME_APPEARANCE_JSON] = encodeSurface(settings.homeAppearance)
            prefs[Keys.DOCK_APPEARANCE_JSON] = encodeSurface(settings.dockAppearance)
            prefs[Keys.FOLDER_APPEARANCE_JSON] = encodeSurface(settings.folderAppearance)
            prefs[Keys.DRAWER_APPEARANCE_JSON] = encodeSurface(settings.drawerAppearance)
            prefs[Keys.AUTO_CHECK_UPDATES] = settings.autoCheckUpdates
            prefs[Keys.LAST_UPDATE_CHECK_MS] = settings.lastUpdateCheckMs
        }
    }

    suspend fun saveWorkspaceItems(items: List<WorkspaceItem>) = withContext(Dispatchers.IO) {
        context.apexDataStore.edit { prefs ->
            prefs[Keys.WORKSPACE_ITEMS_JSON] = encodeWorkspaceItems(items)
        }
    }

    suspend fun saveDockEntries(entries: List<DockEntry>, initialized: Boolean = true) =
        withContext(Dispatchers.IO) {
            context.apexDataStore.edit { prefs ->
                prefs[Keys.DOCK_ITEMS_JSON] = encodeDockEntries(entries)
                prefs[Keys.DOCK_INITIALIZED] = initialized
            }
        }

    suspend fun saveDrawerFolders(folders: List<DrawerFolder>) = withContext(Dispatchers.IO) {
        context.apexDataStore.edit { prefs ->
            prefs[Keys.DRAWER_FOLDERS_JSON] = encodeDrawerFolders(folders)
        }
    }

    suspend fun saveCategoryOverrides(overrides: Map<String, String>) = withContext(Dispatchers.IO) {
        context.apexDataStore.edit { prefs ->
            prefs[Keys.CATEGORY_OVERRIDES_JSON] = encodeStringMap(overrides)
        }
    }

    suspend fun savePerAppIconOverrides(overrides: Map<String, String>) = withContext(Dispatchers.IO) {
        context.apexDataStore.edit { prefs ->
            prefs[Keys.PER_APP_ICON_OVERRIDES_JSON] = encodeStringMap(overrides)
        }
    }

    suspend fun saveFolderSortOrders(orders: Map<String, FolderSortOrder>) = withContext(Dispatchers.IO) {
        context.apexDataStore.edit { prefs ->
            prefs[Keys.FOLDER_SORT_ORDERS_JSON] = encodeStringMap(orders.mapValues { it.value.name })
        }
    }

    private fun encodeSurface(cfg: SurfaceAppearanceConfig): String = JSONObject().apply {
        put("scale", cfg.iconScalePercent.coerceIn(75, 135))
        put("show", cfg.showLabels)
        put("two", cfg.twoLineLabels)
        put("size", cfg.labelSizeSp.coerceIn(10, 16))
        put("mode", cfg.labelColorMode.name)
        put("color", cfg.customLabelColorArgb)
    }.toString()

    private fun decodeSurface(json: String?, fallback: SurfaceAppearanceConfig): SurfaceAppearanceConfig {
        if (json.isNullOrBlank()) return fallback
        return try {
            val obj = JSONObject(json)
            SurfaceAppearanceConfig(
                iconScalePercent = obj.optInt("scale", fallback.iconScalePercent).coerceIn(75, 135),
                showLabels = obj.optBoolean("show", fallback.showLabels),
                twoLineLabels = obj.optBoolean("two", fallback.twoLineLabels),
                labelSizeSp = obj.optInt("size", fallback.labelSizeSp).coerceIn(10, 16),
                labelColorMode = runCatching { LabelColorMode.valueOf(obj.optString("mode")) }.getOrNull() ?: fallback.labelColorMode,
                customLabelColorArgb = obj.optLong("color", fallback.customLabelColorArgb),
            )
        } catch (_: Exception) {
            fallback
        }
    }

    private fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeWorkspaceItem(item: WorkspaceItem): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("col", item.column)
        put("row", item.row)
        when (item) {
            is WorkspaceItem.AppItem -> {
                put("type", "app")
                put("key", item.componentKey)
            }
            is WorkspaceItem.FolderItem -> {
                put("type", "folder")
                put("title", item.title)
                put("keys", JSONArray(item.appKeys))
            }
        }
    }

    private fun decodeWorkspaceItem(obj: JSONObject): WorkspaceItem? {
        return try {
            val id = obj.getString("id")
            val col = obj.optInt("col", 0)
            val row = obj.optInt("row", 4)
            when (obj.optString("type")) {
                "app" -> WorkspaceItem.AppItem(id, col, row, obj.getString("key"))
                "folder" -> {
                    val arr = obj.optJSONArray("keys") ?: JSONArray()
                    val keys = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                    WorkspaceItem.FolderItem(id, col, row, obj.optString("title", "Folder"), keys)
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeWorkspaceItems(items: List<WorkspaceItem>): String {
        val arr = JSONArray()
        items.forEach { arr.put(encodeWorkspaceItem(it)) }
        return arr.toString()
    }

    private fun decodeWorkspaceItems(json: String?): List<WorkspaceItem> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { decodeWorkspaceItem(arr.getJSONObject(it)) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeDockEntries(entries: List<DockEntry>): String {
        val arr = JSONArray()
        for (slot in 0 until DOCK_SLOTS) {
            val entry = entries.firstOrNull { it.slot == slot }
            val obj = JSONObject().apply {
                put("slot", slot)
                entry?.item?.let { put("item", encodeWorkspaceItem(it)) }
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeDockEntries(json: String?): List<DockEntry> {
        val defaults = (0 until DOCK_SLOTS).map { DockEntry(it, null) }
        if (json.isNullOrBlank()) return defaults
        return try {
            val arr = JSONArray(json)
            val map = mutableMapOf<Int, WorkspaceItem?>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val slot = obj.getInt("slot")
                val itemObj = obj.optJSONObject("item")
                map[slot] = itemObj?.let { decodeWorkspaceItem(it) }
            }
            (0 until DOCK_SLOTS).map { DockEntry(it, map[it]) }
        } catch (_: Exception) {
            defaults
        }
    }

    private fun encodeDrawerFolders(folders: List<DrawerFolder>): String {
        val arr = JSONArray()
        folders.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("title", f.title)
                    put("keys", JSONArray(f.appKeys))
                }
            )
        }
        return arr.toString()
    }

    private fun decodeDrawerFolders(json: String?): List<DrawerFolder> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val keysArr = obj.optJSONArray("keys") ?: JSONArray()
                val keys = (0 until keysArr.length()).mapNotNull { keysArr.optString(it).takeIf { s -> s.isNotBlank() } }
                DrawerFolder(obj.getString("id"), obj.optString("title", "Folder"), keys)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeStringMap(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k))
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
