package com.apex.launcher.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apex.launcher.model.CLOCK_MAX_COLS
import com.apex.launcher.model.CLOCK_MAX_ROWS
import com.apex.launcher.model.CLOCK_MIN_COLS
import com.apex.launcher.model.CLOCK_MIN_ROWS
import com.apex.launcher.model.ClockStyle
import com.apex.launcher.model.GRID_COLUMNS
import com.apex.launcher.model.GRID_ROWS
import com.apex.launcher.model.GridBounds
import com.apex.launcher.ui.theme.ApexColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun AnimatedClockWidget(
    bounds: GridBounds,
    cellWidthPx: Float,
    cellHeightPx: Float,
    clockStyle: ClockStyle,
    use24Hour: Boolean,
    isLightWallpaper: Boolean,
    isEditMode: Boolean,
    onEnterResizeMode: () -> Unit,
    onExitResizeMode: () -> Unit,
    onBoundsChanged: (GridBounds) -> Unit,
    onOpenClockApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            val millisUntilNextSecond = 1000L - (now % 1000L)
            delay(millisUntilNextSecond.coerceAtLeast(250L))
        }
    }

    val hourFormat = remember(use24Hour) {
        SimpleDateFormat(if (use24Hour) "HH" else "hh", Locale.getDefault())
    }
    val minFormat = remember { SimpleDateFormat("mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }
    val shortDateFormat = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
    val amPmFormat = remember { SimpleDateFormat("a", Locale.getDefault()) }

    val dateObj = remember(now / 60_000L) { Date(now) }
    val hours = hourFormat.format(dateObj)
    val minutes = minFormat.format(dateObj)
    val fullDate = dateFormat.format(dateObj)
    val shortDate = shortDateFormat.format(dateObj)
    val amPm = amPmFormat.format(dateObj)

    val inkPrimary = if (isLightWallpaper) ApexColors.DarkInkPrimary else ApexColors.TextPrimary
    val inkSecondary = if (isLightWallpaper) ApexColors.DarkInkSecondary else ApexColors.TextSecondary
    val textShadow = remember(isLightWallpaper) {
        Shadow(
            color = if (isLightWallpaper) Color(0x40FFFFFF) else Color(0x70000000),
            offset = Offset(0f, 3f),
            blurRadius = 10f,
        )
    }

    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.7f),
        label = "clockPressScale",
    )

    // Smooth visual scaling during resize
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    val animatedWidthRatio by animateFloatAsState(
        targetValue = bounds.colSpan.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.8f),
        label = "clockWidthSpan",
    )
    val animatedHeightRatio by animateFloatAsState(
        targetValue = bounds.rowSpan.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.8f),
        label = "clockHeightSpan",
    )

    Box(
        modifier = modifier
            .scale(pressScale)
            .clip(RoundedCornerShape(24.dp))
            .then(
                if (isEditMode) {
                    Modifier
                        .background(Color(0x2838BDF8))
                        .border(1.8.dp, ApexColors.Accent, RoundedCornerShape(24.dp))
                } else {
                    Modifier
                }
            )
            .pointerInput(isEditMode, bounds, cellWidthPx, cellHeightPx) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        if (isEditMode) onExitResizeMode() else onOpenClockApp()
                    },
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEnterResizeMode()
                    },
                )
            }
            .then(
                if (isEditMode && cellWidthPx > 0f && cellHeightPx > 0f) {
                    Modifier.pointerInput(bounds, cellWidthPx, cellHeightPx) {
                        detectDragGestures(
                            onDragStart = {
                                dragAccumX = 0f
                                dragAccumY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumX += dragAmount.x
                                dragAccumY += dragAmount.y
                                val dCols = (dragAccumX / cellWidthPx).roundToInt()
                                val dRows = (dragAccumY / cellHeightPx).roundToInt()
                                if (dCols != 0 || dRows != 0) {
                                    val newCol = (bounds.column + dCols).coerceIn(0, GRID_COLUMNS - bounds.colSpan)
                                    val newRow = (bounds.row + dRows).coerceIn(0, GRID_ROWS - bounds.rowSpan)
                                    if (newCol != bounds.column || newRow != bounds.row) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onBoundsChanged(bounds.copy(column = newCol, row = newRow))
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                    }
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                }
            ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val isStacked = (clockStyle == ClockStyle.STACKED || bounds.rowSpan >= 3) &&
                animatedHeightRatio >= 2.6f && animatedWidthRatio >= 3f
            val baseSize = min(maxWidth.value, maxHeight.value)
            val digitSp = if (isStacked) {
                (baseSize * 0.42f).coerceIn(40f, 108f)
            } else {
                (maxHeight.value * 0.56f).coerceIn(26f, 64f)
            }
            val weight = when (clockStyle) {
                ClockStyle.BOLD -> FontWeight.Bold
                ClockStyle.MINIMAL -> FontWeight.Thin
                ClockStyle.STACKED -> FontWeight.Light
            }

            if (isStacked) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    RollingTimeText(
                        value = hours,
                        fontSizeSp = digitSp,
                        fontWeight = weight,
                        color = inkPrimary,
                        shadow = textShadow,
                    )
                    RollingTimeText(
                        value = minutes,
                        fontSizeSp = digitSp,
                        fontWeight = weight,
                        color = if (clockStyle == ClockStyle.MINIMAL) inkPrimary.copy(alpha = 0.85f) else inkPrimary,
                        shadow = textShadow,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = fullDate,
                            style = TextStyle(
                                color = inkSecondary,
                                fontSize = (digitSp * 0.19f).coerceIn(12f, 17f).sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.5.sp,
                                shadow = textShadow,
                            ),
                        )
                        if (!use24Hour) {
                            Text(
                                text = amPm,
                                style = TextStyle(
                                    color = ApexColors.Accent,
                                    fontSize = (digitSp * 0.16f).coerceIn(11f, 14f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = textShadow,
                                ),
                            )
                        }
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        RollingTimeText(
                            value = hours,
                            fontSizeSp = digitSp,
                            fontWeight = weight,
                            color = inkPrimary,
                            shadow = textShadow,
                        )
                        Text(
                            text = ":",
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = weight,
                                fontSize = (digitSp * 0.9f).sp,
                                color = ApexColors.Accent,
                                shadow = textShadow,
                            ),
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        RollingTimeText(
                            value = minutes,
                            fontSizeSp = digitSp,
                            fontWeight = weight,
                            color = inkPrimary,
                            shadow = textShadow,
                        )
                    }
                    if (bounds.rowSpan >= 2 || bounds.colSpan >= 3) {
                        Text(
                            text = if (bounds.colSpan >= 4) fullDate else shortDate,
                            style = TextStyle(
                                color = inkSecondary,
                                fontSize = (digitSp * 0.24f).coerceIn(11f, 15f).sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.3.sp,
                                shadow = textShadow,
                            ),
                        )
                    }
                }
            }
        }

        // Interactive resize handles when in edit/resize mode
        if (isEditMode && cellWidthPx > 0f && cellHeightPx > 0f) {
            ResizeHandle(
                alignment = Alignment.CenterEnd,
                onDragStep = { dx, _ ->
                    val dCols = (dx / cellWidthPx).roundToInt()
                    if (dCols != 0) {
                        val nextSpan = (bounds.colSpan + dCols).coerceIn(
                            CLOCK_MIN_COLS,
                            (GRID_COLUMNS - bounds.column).coerceAtMost(CLOCK_MAX_COLS),
                        )
                        if (nextSpan != bounds.colSpan) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBoundsChanged(bounds.copy(colSpan = nextSpan))
                            return@ResizeHandle true
                        }
                    }
                    false
                },
            )
            ResizeHandle(
                alignment = Alignment.CenterStart,
                onDragStep = { dx, _ ->
                    val dCols = (dx / cellWidthPx).roundToInt()
                    if (dCols != 0) {
                        val newCol = (bounds.column + dCols).coerceIn(0, bounds.column + bounds.colSpan - CLOCK_MIN_COLS)
                        val newSpan = (bounds.colSpan + (bounds.column - newCol)).coerceIn(CLOCK_MIN_COLS, CLOCK_MAX_COLS)
                        if (newCol != bounds.column || newSpan != bounds.colSpan) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBoundsChanged(bounds.copy(column = newCol, colSpan = newSpan))
                            return@ResizeHandle true
                        }
                    }
                    false
                },
            )
            ResizeHandle(
                alignment = Alignment.BottomCenter,
                onDragStep = { _, dy ->
                    val dRows = (dy / cellHeightPx).roundToInt()
                    if (dRows != 0) {
                        val nextSpan = (bounds.rowSpan + dRows).coerceIn(
                            CLOCK_MIN_ROWS,
                            (GRID_ROWS - bounds.row).coerceAtMost(CLOCK_MAX_ROWS),
                        )
                        if (nextSpan != bounds.rowSpan) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBoundsChanged(bounds.copy(rowSpan = nextSpan))
                            return@ResizeHandle true
                        }
                    }
                    false
                },
            )
            ResizeHandle(
                alignment = Alignment.BottomEnd,
                onDragStep = { dx, dy ->
                    val dCols = (dx / cellWidthPx).roundToInt()
                    val dRows = (dy / cellHeightPx).roundToInt()
                    if (dCols != 0 || dRows != 0) {
                        val nextC = (bounds.colSpan + dCols).coerceIn(
                            CLOCK_MIN_COLS,
                            (GRID_COLUMNS - bounds.column).coerceAtMost(CLOCK_MAX_COLS),
                        )
                        val nextR = (bounds.rowSpan + dRows).coerceIn(
                            CLOCK_MIN_ROWS,
                            (GRID_ROWS - bounds.row).coerceAtMost(CLOCK_MAX_ROWS),
                        )
                        if (nextC != bounds.colSpan || nextR != bounds.rowSpan) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBoundsChanged(bounds.copy(colSpan = nextC, rowSpan = nextR))
                            return@ResizeHandle true
                        }
                    }
                    false
                },
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ApexColors.SurfaceGlassElevated)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "${bounds.colSpan}×${bounds.rowSpan}  •  Tap to finish",
                    color = ApexColors.Accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun RollingTimeText(
    value: String,
    fontSizeSp: Float,
    fontWeight: FontWeight,
    color: Color,
    shadow: Shadow,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        value.forEachIndexed { idx, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    (slideInVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f),
                        initialOffsetY = { it / 2 },
                    ) + fadeIn()) togetherWith (slideOutVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f),
                        targetOffsetY = { -it / 2 },
                    ) + fadeOut())
                },
                label = "digit_$idx",
            ) { digit ->
                Text(
                    text = digit.toString(),
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = fontWeight,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 0.94f).sp,
                        letterSpacing = (-2).sp,
                        color = color,
                        shadow = shadow,
                    ),
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.ResizeHandle(
    alignment: Alignment,
    onDragStep: (accumX: Float, accumY: Float) -> Boolean,
) {
    var accumX by remember { mutableFloatStateOf(0f) }
    var accumY by remember { mutableFloatStateOf(0f) }

    val offset = when (alignment) {
        Alignment.BottomEnd -> IntOffset(-4, -4)
        Alignment.BottomCenter -> IntOffset(0, -4)
        Alignment.CenterEnd -> IntOffset(-4, 0)
        Alignment.CenterStart -> IntOffset(4, 0)
        else -> IntOffset.Zero
    }

    Box(
        modifier = Modifier
            .align(alignment)
            .offset { offset }
            .size(28.dp)
            .pointerInput(alignment) {
                detectDragGestures(
                    onDragStart = {
                        accumX = 0f
                        accumY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumX += dragAmount.x
                        accumY += dragAmount.y
                        if (onDragStep(accumX, accumY)) {
                            accumX = 0f
                            accumY = 0f
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(ApexColors.Accent)
                .border(2.dp, Color.White, CircleShape),
        )
    }
}
