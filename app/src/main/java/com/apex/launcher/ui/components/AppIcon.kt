package com.apex.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apex.launcher.model.AppInfo
import com.apex.launcher.ui.theme.ApexColors

@Composable
fun CircularAppBadge(
    app: AppInfo,
    iconBitmap: ImageBitmap?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        val alpha = if (app.isQuiet) 0.45f else 1f
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(alpha),
            )
        } else {
            val initial = remember(app.label) {
                app.label.firstOrNull()?.uppercase() ?: "?"
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(ApexColors.SurfaceCard)
                    .border(1.dp, ApexColors.Hairline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    color = ApexColors.TextPrimary,
                    fontSize = (size.value * 0.4f).sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (app.isWorkProfile) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size((size.value * 0.34f).dp.coerceAtLeast(14.dp))
                    .clip(CircleShape)
                    .background(if (app.isQuiet) Color(0xFF475569) else Color(0xFFE2E8F0))
                    .border(1.dp, Color(0xFF0F172A), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Work,
                    contentDescription = "Work profile app",
                    tint = if (app.isQuiet) Color(0xFFCBD5E1) else Color(0xFF0F172A),
                    modifier = Modifier.size((size.value * 0.21f).dp.coerceAtLeast(9.dp)),
                )
            }
        }
    }
}

@Composable
fun CircularFolderBadge(
    apps: List<AppInfo>,
    getIcon: (AppInfo) -> ImageBitmap?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(3.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(Color(0x661E293B))
            .border(1.2.dp, Color(0x44FFFFFF), CircleShape)
            .padding(size * 0.14f),
        contentAlignment = Alignment.Center,
    ) {
        val preview = apps.take(4)
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (r in 0..1) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (c in 0..1) {
                        val idx = r * 2 + c
                        val app = preview.getOrNull(idx)
                        if (app != null) {
                            val bmp = getIcon(app)
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(1.5.dp)
                                        .aspectRatio(1f),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(1.5.dp)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(ApexColors.AccentSoft),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).padding(1.5.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LabeledAppIcon(
    app: AppInfo,
    iconBitmap: ImageBitmap?,
    showLabel: Boolean = true,
    twoLineLabels: Boolean = false,
    labelSizeSp: Int = 12,
    labelColor: Color = ApexColors.TextPrimary,
    iconSize: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularAppBadge(
            app = app,
            iconBitmap = iconBitmap,
            size = iconSize,
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.label,
                color = labelColor,
                fontSize = labelSizeSp.sp,
                lineHeight = (labelSizeSp + 2).sp,
                fontWeight = FontWeight.Medium,
                maxLines = if (twoLineLabels) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(74.dp),
            )
        }
    }
}

@Composable
fun LabeledFolderIcon(
    title: String,
    apps: List<AppInfo>,
    getIcon: (AppInfo) -> ImageBitmap?,
    showLabel: Boolean = true,
    twoLineLabels: Boolean = false,
    labelSizeSp: Int = 12,
    labelColor: Color = ApexColors.TextPrimary,
    iconSize: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularFolderBadge(
            apps = apps,
            getIcon = getIcon,
            size = iconSize,
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                color = labelColor,
                fontSize = labelSizeSp.sp,
                lineHeight = (labelSizeSp + 2).sp,
                fontWeight = FontWeight.Medium,
                maxLines = if (twoLineLabels) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(74.dp),
            )
        }
    }
}
