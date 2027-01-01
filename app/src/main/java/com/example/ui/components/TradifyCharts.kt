package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.FormatUtils
import com.example.ui.motion.TradifyMotion
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.TradifyTheme
import kotlin.math.abs
import kotlin.math.max

data class ChartBarPoint(
    val label: String,
    val valueCents: Long
)

/**
 * Refined native Compose Canvas diverging bar chart with:
 * - Smooth animated bar growth (respects reduced motion)
 * - Tap-to-inspect exact tabular USD readout
 * - Restrained charcoal grid & emerald/muted-red bars
 */
@Composable
fun UsdBarChart(
    points: List<ChartBarPoint>,
    modifier: Modifier = Modifier,
    emptyMessage: String = "No trade data for this period."
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodySmall,
                color = TradifyTheme.colors.mutedText
            )
        }
        return
    }

    val ext = TradifyTheme.colors
    val reduced = TradifyTheme.reducedMotion
    val haptics = LocalHapticFeedback.current
    val profitColor = ext.profit
    val lossColor = ext.loss
    val gridColor = ext.cardBorder
    val selectedAccent = MaterialTheme.colorScheme.onBackground

    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

    // Smooth bar growth animation keyed by dataset signature
    val growth = remember(points) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(points, reduced) {
        if (reduced) {
            growth.snapTo(1f)
        } else {
            growth.snapTo(0f)
            growth.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = TradifyMotion.CHART_DRAW_MS,
                    easing = TradifyMotion.EaseOutExpo
                )
            )
        }
    }

    val maxAbs = max(1L, points.maxOf { abs(it.valueCents) })
    val maxVal = points.maxOf { it.valueCents }
    val minVal = points.minOf { it.valueCents }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val active = selectedIndex?.let { points.getOrNull(it) }
            if (active != null) {
                Text(
                    text = "${active.label}  ${FormatUtils.formatUsd(active.valueCents, showSign = true)}",
                    style = MoneySmallStyle,
                    color = when {
                        active.valueCents > 0L -> profitColor
                        active.valueCents < 0L -> lossColor
                        else -> ext.mutedText
                    }
                )
                Text(
                    text = "Tap to clear",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.dimText
                )
            } else {
                Text(
                    text = "High ${FormatUtils.formatUsd(maxVal, showSign = true)}",
                    style = MoneySmallStyle,
                    color = if (maxVal > 0L) profitColor else ext.mutedText
                )
                Text(
                    text = "Low ${FormatUtils.formatUsd(minVal, showSign = true)}",
                    style = MoneySmallStyle,
                    color = if (minVal < 0L) lossColor else ext.mutedText
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val slot = size.width.toFloat() / points.size.toFloat()
                        val idx = (offset.x / slot).toInt().coerceIn(0, points.lastIndex)
                        selectedIndex = if (selectedIndex == idx) null else idx
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val midY = height / 2f
                val maxBarHalf = height * 0.42f
                val progress = growth.value

                drawLine(
                    color = gridColor,
                    start = Offset(0f, midY),
                    end = Offset(width, midY),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gridColor.copy(alpha = 0.4f),
                    start = Offset(0f, midY - maxBarHalf),
                    end = Offset(width, midY - maxBarHalf),
                    strokeWidth = 0.75.dp.toPx()
                )
                drawLine(
                    color = gridColor.copy(alpha = 0.4f),
                    start = Offset(0f, midY + maxBarHalf),
                    end = Offset(width, midY + maxBarHalf),
                    strokeWidth = 0.75.dp.toPx()
                )

                val count = points.size
                val slotWidth = width / count.toFloat()
                val barWidth = (slotWidth * 0.52f).coerceIn(6f, 28.dp.toPx())

                points.forEachIndexed { index, pt ->
                    val isSelected = selectedIndex == index
                    val ratio = abs(pt.valueCents).toFloat() / maxAbs.toFloat()
                    val fullHeight = (ratio * maxBarHalf).coerceAtLeast(if (pt.valueCents != 0L) 3.dp.toPx() else 1.5.dp.toPx())
                    val barHeight = fullHeight * progress
                    val left = slotWidth * index + (slotWidth - barWidth) / 2f
                    val baseColor = when {
                        pt.valueCents > 0L -> profitColor
                        pt.valueCents < 0L -> lossColor
                        else -> gridColor
                    }
                    val color = if (selectedIndex != null && !isSelected) baseColor.copy(alpha = 0.3f) else baseColor
                    val top = if (pt.valueCents >= 0L) midY - barHeight else midY
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    if (isSelected) {
                        drawRoundRect(
                            color = selectedAccent.copy(alpha = 0.8f),
                            topLeft = Offset(left - 1.5.dp.toPx(), top - 1.5.dp.toPx()),
                            size = Size(barWidth + 3.dp.toPx(), barHeight + 3.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        val step = if (points.size <= 6) 1 else (points.size + 4) / 5
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (points.size == 1) Arrangement.Center else Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                if (idx % step == 0 || idx == points.lastIndex) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedIndex == idx) selectedAccent else ext.dimText,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

/**
 * Refined native Compose Canvas cumulative equity curve with animated PathMeasure line drawing.
 */
@Composable
fun UsdEquityCurveChart(
    dailyNetCents: List<Pair<String, Long>>,
    modifier: Modifier = Modifier
) {
    if (dailyNetCents.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log completed trades to build your USD equity curve.",
                style = MaterialTheme.typography.bodySmall,
                color = TradifyTheme.colors.mutedText
            )
        }
        return
    }

    val cumulative = remember(dailyNetCents) {
        val list = mutableListOf(0L)
        var running = 0L
        dailyNetCents.forEach { (_, delta) ->
            running += delta
            list.add(running)
        }
        list
    }

    val reduced = TradifyTheme.reducedMotion
    val reveal = remember(dailyNetCents) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(dailyNetCents, reduced) {
        if (reduced) {
            reveal.snapTo(1f)
        } else {
            reveal.snapTo(0f)
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = TradifyMotion.CHART_DRAW_MS + 140,
                    easing = TradifyMotion.EaseOutExpo
                )
            )
        }
    }

    val minY = cumulative.minOrNull() ?: 0L
    val maxY = cumulative.maxOrNull() ?: 0L
    val range = max(1L, maxY - minY)
    val finalNet = cumulative.last()

    val ext = TradifyTheme.colors
    val lineColor = if (finalNet >= 0L) ext.profit else ext.loss
    val gridColor = ext.cardBorder

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Peak ${FormatUtils.formatUsd(maxY, showSign = true)}",
                style = MoneySmallStyle,
                color = ext.mutedText
            )
            Text(
                text = "Net ${FormatUtils.formatUsd(finalNet, showSign = true)}",
                style = MoneySmallStyle,
                color = lineColor
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .padding(vertical = 4.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val padY = 8.dp.toPx()
                val usableH = h - padY * 2f

                fun yFor(cents: Long): Float {
                    val norm = (cents - minY).toFloat() / range.toFloat()
                    return (h - padY) - norm * usableH
                }

                if (minY <= 0L && maxY >= 0L) {
                    val zY = yFor(0L)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, zY),
                        end = Offset(w, zY),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }

                val stepX = if (cumulative.size <= 1) w else w / (cumulative.size - 1).toFloat()
                val fullPath = Path()
                cumulative.forEachIndexed { i, value ->
                    val x = i * stepX
                    val y = yFor(value)
                    if (i == 0) fullPath.moveTo(x, y) else fullPath.lineTo(x, y)
                }

                val measure = PathMeasure()
                measure.setPath(fullPath, false)
                val partialPath = Path()
                val segmentLen = measure.length * reveal.value
                measure.getSegment(0f, segmentLen, partialPath, true)

                // Soft understated fill under curve
                val areaPath = Path().apply {
                    val endX = ((cumulative.size - 1) * stepX) * reveal.value
                    cumulative.forEachIndexed { i, value ->
                        val x = i * stepX
                        if (x <= endX + 1f) {
                            val y = yFor(value)
                            if (i == 0) {
                                moveTo(x, h)
                                lineTo(x, y)
                            } else {
                                lineTo(x, y)
                            }
                        }
                    }
                    lineTo(endX, h)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.14f), Color.Transparent)
                    )
                )

                drawPath(
                    path = partialPath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                if (reveal.value > 0.96f) {
                    val lastX = (cumulative.size - 1) * stepX
                    val lastY = yFor(finalNet)
                    drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = Offset(lastX, lastY))
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dailyNetCents.first().first,
                style = MaterialTheme.typography.labelSmall,
                color = ext.dimText
            )
            Text(
                text = "Floor ${FormatUtils.formatUsd(minY, showSign = true)}",
                style = MoneySmallStyle,
                color = ext.dimText
            )
            Text(
                text = dailyNetCents.last().first,
                style = MaterialTheme.typography.labelSmall,
                color = ext.dimText
            )
        }
    }
}

/**
 * Animated Win/Loss/Breakeven horizontal ratio bar.
 */
@Composable
fun OutcomeBreakdownBar(
    wins: Int,
    losses: Int,
    breakeven: Int,
    modifier: Modifier = Modifier
) {
    val total = (wins + losses + breakeven).coerceAtLeast(1)
    val ext = TradifyTheme.colors
    val reduced = TradifyTheme.reducedMotion
    val reveal = remember(wins, losses, breakeven) { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(wins, losses, breakeven, reduced) {
        if (reduced) reveal.snapTo(1f)
        else {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(420, easing = TradifyMotion.EaseOutExpo))
        }
    }

    val winColor = ext.profit
    val lossColor = ext.loss
    val beColor = ext.warning
    val trackColor = ext.cardElevated

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
    ) {
        val w = size.width
        val h = size.height
        val r = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(color = trackColor, size = Size(w, h), cornerRadius = r)
        if (wins + losses + breakeven == 0) return@Canvas

        val p = reveal.value
        val winW = w * (wins.toFloat() / total.toFloat()) * p
        val lossW = w * (losses.toFloat() / total.toFloat()) * p
        val beW = (w * p - winW - lossW).coerceAtLeast(0f)

        var x = 0f
        if (winW > 0f) {
            drawRect(color = winColor, topLeft = Offset(x, 0f), size = Size(winW, h))
            x += winW
        }
        if (lossW > 0f) {
            drawRect(color = lossColor, topLeft = Offset(x, 0f), size = Size(lossW, h))
            x += lossW
        }
        if (beW > 0f) {
            drawRect(color = beColor, topLeft = Offset(x, 0f), size = Size(beW, h))
        }
    }
}
