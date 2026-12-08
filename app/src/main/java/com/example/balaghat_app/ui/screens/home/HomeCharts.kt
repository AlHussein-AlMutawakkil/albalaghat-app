package com.example.balaghat_app.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.PeriodBarPoint
import com.example.balaghat_app.domain.model.TypeCount
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiEmptyState
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import com.example.balaghat_app.ui.theme.ChartSeriesPalette
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun TypePieChartCard(
    breakdown: List<TypeCount>,
    onTypeClick: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val total = remember(breakdown) { breakdown.sumOf { it.count } }
    val noTypeLabel = stringResource(R.string.label_no_type)

    OneUiCard(
        modifier = modifier,
        cornerRadius = BalaghatDimens.CompactCardCornerRadius,
        contentPaddingVertical = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.stat_by_type),
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (breakdown.isEmpty() || total == 0) {
                OneUiEmptyState(
                    icon = Icons.Outlined.PieChart,
                    message = stringResource(R.string.stat_empty_charts)
                )
            } else {
                val mutedColor = BalaghatTheme.colors.secondaryText.copy(alpha = 0.45f)
                val slices = remember(breakdown, total, mutedColor) {
                    var currentAngle = -90f
                    breakdown.mapIndexed { index, item ->
                        val sweep = (item.count.toFloat() / total.toFloat()) * 360f
                        val start = currentAngle
                        currentAngle += sweep
                        val sliceColor = item.type?.color?.let { Color(it.toInt()) }
                            ?: if (item.type == null) {
                                mutedColor
                            } else {
                                ChartSeriesPalette[index % ChartSeriesPalette.size]
                            }
                        Triple(
                            item,
                            sliceColor,
                            start to sweep
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackVertically = maxWidth < 310.dp
                    val donutContent: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier.size(if (stackVertically) 128.dp else 132.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(slices) {
                                        detectTapGestures { offset ->
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f
                                            val dx = offset.x - cx
                                            val dy = offset.y - cy
                                            val dist = hypot(dx, dy)
                                            val outerR = minOf(cx, cy)
                                            val innerR = outerR * 0.42f
                                            if (dist in innerR..outerR) {
                                                var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                                if (deg < -90f) deg += 360f
                                                val hit = slices.firstOrNull { (_, _, angles) ->
                                                    val (start, sweep) = angles
                                                    deg >= start && deg <= start + sweep
                                                }
                                                hit?.let { (tc, _, _) ->
                                                    tc.type?.id?.let(onTypeClick)
                                                }
                                            }
                                        }
                                    }
                            ) {
                                val strokePx = 26.dp.toPx()
                                val diameter = size.minDimension - strokePx
                                val topLeft = Offset(
                                    (size.width - diameter) / 2f,
                                    (size.height - diameter) / 2f
                                )
                                val arcSize = Size(diameter, diameter)

                                slices.forEach { (_, color, angles) ->
                                    val (start, sweep) = angles
                                    drawArc(
                                        color = color,
                                        startAngle = start,
                                        sweepAngle = (sweep - if (slices.size > 1) 2f else 0f).coerceAtLeast(1f),
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                    )
                                }
                            }

                            Text(
                                text = total.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = BalaghatTheme.colors.primaryText
                            )
                        }
                    }

                    val legendContent: @Composable (Modifier) -> Unit = { legMod ->
                        Column(
                            modifier = legMod,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slices.forEach { (item, color, _) ->
                                val pct = ((item.count.toFloat() / total.toFloat()) * 100f).toInt()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = item.type != null) {
                                            item.type?.id?.let(onTypeClick)
                                        }
                                        .padding(vertical = 3.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.type?.name ?: noTypeLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BalaghatTheme.colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${item.count} ($pct%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BalaghatTheme.colors.secondaryText
                                    )
                                }
                            }
                        }
                    }

                    if (stackVertically) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            donutContent()
                            Spacer(modifier = Modifier.height(14.dp))
                            legendContent(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            donutContent()
                            Spacer(modifier = Modifier.width(18.dp))
                            legendContent(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrendBarChartCard(
    points: List<PeriodBarPoint>,
    onBarClick: (PeriodBarPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxCount = remember(points) { (points.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1) }
    val hasAny = remember(points) { points.any { it.count > 0 } }
    val trackColor = BalaghatTheme.colors.tabContainer
    val barColor = ChartSeriesPalette.first()

    OneUiCard(
        modifier = modifier,
        cornerRadius = BalaghatDimens.CompactCardCornerRadius,
        contentPaddingVertical = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.stat_trend),
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (!hasAny) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.stat_empty_charts),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    points.forEach { point ->
                        val ratio = point.count.toFloat() / maxCount.toFloat()
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onBarClick(point) }
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = if (point.count > 0) point.count.toString() else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = BalaghatTheme.colors.secondaryText,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Canvas(
                                modifier = Modifier
                                    .width(18.dp)
                                    .weight(1f)
                            ) {
                                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset.Zero,
                                    size = size,
                                    cornerRadius = corner
                                )
                                if (point.count > 0) {
                                    val barHeight = (size.height * ratio).coerceAtLeast(8.dp.toPx())
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(0f, size.height - barHeight),
                                        size = Size(size.width, barHeight),
                                        cornerRadius = corner
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = point.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = BalaghatTheme.colors.secondaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}

data class BreakdownEntry(
    val id: Long?,
    val label: String,
    val color: Long?,
    val count: Int
)

@Composable
fun CategoryBreakdownCard(
    title: String,
    entries: List<BreakdownEntry>,
    onEntryClick: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val total = remember(entries) { entries.sumOf { it.count } }

    OneUiCard(
        modifier = modifier,
        cornerRadius = BalaghatDimens.CompactCardCornerRadius,
        contentPaddingVertical = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (entries.isEmpty() || total == 0) {
                OneUiEmptyState(
                    icon = Icons.Outlined.PieChart,
                    message = stringResource(R.string.stat_empty_charts)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    entries.forEachIndexed { index, item ->
                        val ratio = item.count.toFloat() / total.toFloat()
                        val pct = (ratio * 100f).toInt()
                        val barColor = item.color?.let { Color(it.toInt()) }
                            ?: if (item.id == null) {
                                BalaghatTheme.colors.secondaryText.copy(alpha = 0.45f)
                            } else {
                                ChartSeriesPalette[index % ChartSeriesPalette.size]
                            }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = item.id != null) {
                                    onEntryClick(item.id)
                                }
                                .padding(vertical = 3.dp, horizontal = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BalaghatTheme.colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${item.count} ($pct%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BalaghatTheme.colors.secondaryText
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(BalaghatTheme.colors.tabContainer)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio.coerceIn(0.03f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
