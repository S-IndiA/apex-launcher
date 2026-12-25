package com.apex.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.apex.launcher.data.IconPackManager
import com.apex.launcher.model.AppInfo
import com.apex.launcher.model.IconPackInfo
import com.apex.launcher.ui.theme.ApexColors

@Composable
fun AppIconPickerDialog(
    app: AppInfo,
    installedPacks: List<IconPackInfo>,
    iconPackManager: IconPackManager,
    onSelectOverride: (packPkg: String, drawableName: String) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    val activePack = installedPacks.firstOrNull()
    val drawables = remember(activePack?.packageName) {
        activePack?.let { iconPackManager.getPackDrawableNames(it.packageName, 80) }.orEmpty()
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF141820))
                .border(1.dp, ApexColors.Hairline, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Edit Icon — ${app.label}",
                color = ApexColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (activePack == null || drawables.isEmpty()) {
                Text(
                    text = "No third-party icon packs with selectable icons are currently installed.",
                    color = ApexColors.TextSecondary,
                    fontSize = 13.sp,
                )
            } else {
                Text(
                    text = "From ${activePack.label}",
                    color = ApexColors.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    items(drawables, key = { it }) { name ->
                        val bmp = remember(activePack.packageName, name) {
                            runCatching {
                                val d = iconPackManager.loadDrawableByName(activePack.packageName, name) ?: return@runCatching null
                                val b = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
                                val c = Canvas(b)
                                d.setBounds(0, 0, 120, 120)
                                d.draw(c)
                                b.asImageBitmap()
                            }.getOrNull()
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color(0x28FFFFFF))
                                .clickable { onSelectOverride(activePack.packageName, name) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (bmp != null) {
                                Image(bitmap = bmp, contentDescription = name, modifier = Modifier.size(44.dp).clip(CircleShape))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutlinedButton(onClick = onResetDefault) { Text("Reset Default") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}
