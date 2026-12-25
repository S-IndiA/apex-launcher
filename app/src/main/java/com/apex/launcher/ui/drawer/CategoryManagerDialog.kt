package com.apex.launcher.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.apex.launcher.model.AppInfo
import com.apex.launcher.model.CategorySortOrder
import com.apex.launcher.model.LauncherSettings
import com.apex.launcher.ui.theme.ApexColors

@Composable
fun CategoryManagerDialog(
    settings: LauncherSettings,
    orderedCategoryKeys: List<String>,
    allApps: List<AppInfo>,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onAssignAppsToCategory: (categoryKey: String, selectedAppKeys: Set<String>) -> Unit,
    onResetCategories: () -> Unit,
    onDismiss: () -> Unit,
) {
    var newCategoryName by remember { mutableStateOf("") }
    var renamingKey by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    var managingAppsKey by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ApexColors.SurfaceGlassElevated)
                .border(1.dp, ApexColors.Hairline, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Customize Categories",
                    color = ApexColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ApexColors.TextSecondary)
                }
            }

            // Grid Columns (2 vs 3 side-by-side) & Sort Order (A–Z vs Custom)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = settings.categoryGridColumns == 2,
                    onClick = { onUpdateSettings(settings.copy(categoryGridColumns = 2)) },
                    label = { Text("2 cols", fontSize = 12.sp) },
                )
                FilterChip(
                    selected = settings.categoryGridColumns == 3,
                    onClick = { onUpdateSettings(settings.copy(categoryGridColumns = 3)) },
                    label = { Text("3 cols", fontSize = 12.sp) },
                )
                Spacer(modifier = Modifier.weight(1f))
                FilterChip(
                    selected = settings.categorySortOrder == CategorySortOrder.ALPHABETICAL,
                    onClick = { onUpdateSettings(settings.copy(categorySortOrder = CategorySortOrder.ALPHABETICAL)) },
                    label = { Text("A–Z", fontSize = 12.sp) },
                )
                FilterChip(
                    selected = settings.categorySortOrder == CategorySortOrder.CUSTOM,
                    onClick = {
                        onUpdateSettings(
                            settings.copy(
                                categorySortOrder = CategorySortOrder.CUSTOM,
                                customCategoryOrder = if (settings.customCategoryOrder.isEmpty()) orderedCategoryKeys else settings.customCategoryOrder,
                            )
                        )
                    },
                    label = { Text("Custom", fontSize = 12.sp) },
                )
            }

            // Add new custom category
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    placeholder = { Text("New category name", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        val trimmed = newCategoryName.trim()
                        if (trimmed.isNotEmpty() && trimmed !in settings.customCategories) {
                            onUpdateSettings(
                                settings.copy(
                                    customCategories = settings.customCategories + trimmed,
                                    customCategoryOrder = (settings.customCategoryOrder + trimmed).distinct(),
                                )
                            )
                            newCategoryName = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ApexColors.Accent),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add category", tint = Color(0xFF06202F))
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(orderedCategoryKeys, key = { _, k -> k }) { index, key ->
                    val displayName = settings.categoryRenames[key] ?: key
                    val count = allApps.count { it.category == key }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x55262629))
                            .clickable { managingAppsKey = key }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                color = ApexColors.TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$count apps • Tap to edit apps",
                                color = ApexColors.TextSecondary,
                                fontSize = 11.sp,
                            )
                        }
                        if (settings.categorySortOrder == CategorySortOrder.CUSTOM) {
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutable = orderedCategoryKeys.toMutableList()
                                        val tmp = mutable[index - 1]
                                        mutable[index - 1] = mutable[index]
                                        mutable[index] = tmp
                                        onUpdateSettings(settings.copy(customCategoryOrder = mutable))
                                    }
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = ApexColors.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (index < orderedCategoryKeys.lastIndex) {
                                        val mutable = orderedCategoryKeys.toMutableList()
                                        val tmp = mutable[index + 1]
                                        mutable[index + 1] = mutable[index]
                                        mutable[index] = tmp
                                        onUpdateSettings(settings.copy(customCategoryOrder = mutable))
                                    }
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = ApexColors.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(
                            onClick = {
                                renamingKey = key
                                renameText = displayName
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = ApexColors.Accent, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                onUpdateSettings(
                                    settings.copy(
                                        customCategories = settings.customCategories - key,
                                        hiddenCategories = (settings.hiddenCategories + key).distinct(),
                                    )
                                )
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hide/Delete", tint = ApexColors.Danger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutlinedButton(onClick = onResetCategories) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset Smart", fontSize = 12.sp)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ApexColors.Accent),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF06202F), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Done", color = Color(0xFF06202F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Rename dialog
    if (renamingKey != null) {
        AlertDialog(
            onDismissRequest = { renamingKey = null },
            title = { Text("Rename Category") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val key = renamingKey ?: return@TextButton
                    val next = renameText.trim()
                    if (next.isNotEmpty()) {
                        onUpdateSettings(settings.copy(categoryRenames = settings.categoryRenames + (key to next)))
                    }
                    renamingKey = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingKey = null }) { Text("Cancel") }
            },
        )
    }

    // Multi-select app picker dialog for assigning apps into a category
    if (managingAppsKey != null) {
        val catKey = managingAppsKey!!
        val displayTitle = settings.categoryRenames[catKey] ?: catKey
        var selectedKeys by remember(catKey, allApps) {
            mutableStateOf(allApps.filter { it.category == catKey }.map { it.componentKey }.toSet())
        }
        Dialog(onDismissRequest = { managingAppsKey = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ApexColors.SurfaceGlassElevated)
                    .border(1.dp, ApexColors.Hairline, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Apps in $displayTitle",
                    color = ApexColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(allApps, key = { _, a -> a.componentKey }) { _, app ->
                        val checked = app.componentKey in selectedKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedKeys = if (checked) selectedKeys - app.componentKey else selectedKeys + app.componentKey
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    selectedKeys = if (on) selectedKeys + app.componentKey else selectedKeys - app.componentKey
                                },
                            )
                            Text(
                                text = app.label,
                                color = ApexColors.TextPrimary,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { managingAppsKey = null }) { Text("Cancel") }
                    TextButton(onClick = {
                        onAssignAppsToCategory(catKey, selectedKeys)
                        managingAppsKey = null
                    }) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}
