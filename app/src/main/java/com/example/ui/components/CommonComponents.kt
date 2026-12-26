package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PriceHistoryEntity
import com.example.ui.Formatters
import com.example.ui.theme.DhahabTheme
import com.example.ui.theme.NumericFontFamily
import kotlin.math.roundToInt

@Composable
fun LivePulseBadge(
    isLive: Boolean,
    modifier: Modifier = Modifier,
) {
    val market = DhahabTheme.market
    val dotColor = if (isLive) market.bullish else MaterialTheme.colorScheme.primary
    val bgColor = if (isLive) market.bullishContainer else MaterialTheme.colorScheme.primaryContainer
    val label = if (isLive) "مباشر" else "محفوظ"

    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_scale",
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_alpha",
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.size(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isLive) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .scale(pulseScale)
                            .alpha(pulseAlpha)
                            .background(dotColor, CircleShape),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(dotColor, CircleShape),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = dotColor,
            )
        }
    }
}

@Composable
fun PriceChangeChip(
    changePercent: Double,
    changeEgp: Double? = null,
    modifier: Modifier = Modifier,
) {
    val market = DhahabTheme.market
    val (color, bg, icon) = when {
        changePercent > 0.005 -> Triple(
            market.bullish,
            market.bullishContainer,
            Icons.AutoMirrored.Rounded.TrendingUp,
        )
        changePercent < -0.005 -> Triple(
            market.bearish,
            market.bearishContainer,
            Icons.AutoMirrored.Rounded.TrendingDown,
        )
        else -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant,
            Icons.Rounded.Remove,
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (changeEgp != null && kotlin.math.abs(changeEgp) >= 1.0) {
                    "${Formatters.formatPercent(changePercent)} (${Formatters.formatSignedEgp(changeEgp)})"
                } else {
                    Formatters.formatPercent(changePercent)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = NumericFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = color,
            )
        }
    }
}

@Composable
fun PriceSparklineChart(
    history: List<PriceHistoryEntity>,
    currentPrice: Double,
    baselinePrice: Double,
    lineColor: Color,
    modifier: Modifier = Modifier,
    use24k: Boolean = false,
) {
    val orderedPoints = remember(history, currentPrice, use24k) {
        val raw = history.reversed().map { entry ->
            entry.timestampMillis to if (use24k) entry.gram24kEgp else entry.gram21kEgp
        }.toMutableList()
        if (raw.isEmpty() && currentPrice > 0) {
            val now = System.currentTimeMillis()
            raw.add((now - 60_000L) to currentPrice)
            raw.add(now to currentPrice)
        } else if (raw.size == 1 && currentPrice > 0) {
            raw.add(System.currentTimeMillis() to currentPrice)
        }
        raw
    }

    var selectedIndex by remember(orderedPoints) { mutableStateOf<Int?>(null) }
    val activePoint = selectedIndex?.let { idx -> orderedPoints.getOrNull(idx) }
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val baselineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (activePoint != null) {
                    "السعر في ${Formatters.formatTime(activePoint.first)}"
                } else {
                    "حركة السوق المسجّلة"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${Formatters.formatEgp(activePoint?.second ?: currentPrice, decimals = true)} ج.م",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = NumericFontFamily,
                    fontFeatureSettings = "tnum",
                ),
                color = if (activePoint != null) lineColor else MaterialTheme.colorScheme.onSurface,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        ) {
            if (orderedPoints.size >= 2) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 14.dp)
                        .pointerInput(orderedPoints) {
                            detectTapGestures(
                                onPress = { offset ->
                                    val ratio = (offset.x / size.width).coerceIn(0f, 1f)
                                    selectedIndex = (ratio * (orderedPoints.size - 1)).roundToInt()
                                    tryAwaitRelease()
                                    selectedIndex = null
                                }
                            )
                        }
                        .pointerInput(orderedPoints) {
                            detectHorizontalDragGestures(
                                onDragEnd = { selectedIndex = null },
                                onDragCancel = { selectedIndex = null },
                                onHorizontalDrag = { change, _ ->
                                    val ratio = (change.position.x / size.width).coerceIn(0f, 1f)
                                    selectedIndex = (ratio * (orderedPoints.size - 1)).roundToInt()
                                }
                            )
                        },
                ) {
                    val values = orderedPoints.map { it.second }
                    val minRaw = minOf(values.min(), if (baselinePrice > 0) baselinePrice else values.min())
                    val maxRaw = maxOf(values.max(), if (baselinePrice > 0) baselinePrice else values.max())
                    val span = (maxRaw - minRaw).takeIf { it > 0.5 } ?: (maxRaw * 0.004).coerceAtLeast(5.0)
                    val minVal = minRaw - span * 0.15
                    val maxVal = maxRaw + span * 0.15
                    val range = maxVal - minVal

                    fun yFor(v: Double): Float {
                        val norm = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
                        return size.height * (1f - norm)
                    }

                    // Subtle horizontal grid lines
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                    )

                    // Baseline reference line
                    if (baselinePrice > 0) {
                        val baseY = yFor(baselinePrice)
                        drawLine(
                            color = baselineColor,
                            start = Offset(0f, baseY),
                            end = Offset(size.width, baseY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                        )
                    }

                    val stepX = size.width / (orderedPoints.size - 1).coerceAtLeast(1)
                    val linePath = Path()
                    val fillPath = Path()

                    orderedPoints.forEachIndexed { idx, (_, value) ->
                        val x = idx * stepX
                        val y = yFor(value)
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            val prevX = (idx - 1) * stepX
                            val prevY = yFor(orderedPoints[idx - 1].second)
                            val cx = (prevX + x) / 2f
                            linePath.cubicTo(cx, prevY, cx, y, x, y)
                            fillPath.cubicTo(cx, prevY, cx, y, x, y)
                        }
                    }
                    fillPath.lineTo(size.width, size.height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.28f),
                                lineColor.copy(alpha = 0.0f),
                            )
                        ),
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Latest dot or touched dot
                    val dotIdx = selectedIndex ?: orderedPoints.lastIndex
                    val dotX = dotIdx * stepX
                    val dotY = yFor(orderedPoints[dotIdx].second)
                    if (selectedIndex != null) {
                        drawLine(
                            color = lineColor.copy(alpha = 0.5f),
                            start = Offset(dotX, 0f),
                            end = Offset(dotX, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = Offset(dotX, dotY))
                    drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(dotX, dotY))
                }
            } else {
                Text(
                    text = "جاري جمع نقاط الأسعار المباشرة…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "خط الأساس: ${if (baselinePrice > 0) "${Formatters.formatEgp(baselinePrice)} ج.م" else "--"}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = NumericFontFamily,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "اسحب على المخطط لقراءة أي لحظة",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
fun StatLabelValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                fontFeatureSettings = "tnum",
            ),
            color = valueColor,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}
