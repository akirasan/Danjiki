package com.example.danjiki.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.danjiki.model.DailyWeekProgress
import com.example.danjiki.model.WeeklyGoalStatus
import com.example.danjiki.ui.theme.DanjikiTheme
import com.example.danjiki.util.TimeFormatters
import java.time.LocalDate

private val CHART_TOP_STATUS_HEIGHT = 22.dp
private val CHART_TOP_GAP = 6.dp
private val CHART_BAR_AREA_HEIGHT = 136.dp
private val CHART_BOTTOM_GAP = 8.dp
private val CHART_DAY_LABEL_HEIGHT = 26.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyProgressChartCard(
    weekDays: List<DailyWeekProgress>,
    goalHours: Int,
    modifier: Modifier = Modifier
) {
    if (weekDays.isEmpty()) return

    val defaultSelectedDate = remember(weekDays) {
        weekDays.firstOrNull { it.isToday }?.date ?: weekDays.first().date
    }
    var selectedDate by remember(defaultSelectedDate) { mutableStateOf(defaultSelectedDate) }
    val selectedDay = weekDays.firstOrNull { it.date == selectedDate } ?: weekDays.first()

    val metCount = weekDays.count { it.goalStatus == WeeklyGoalStatus.MET }
    val weekRangeLabel = remember(weekDays) {
        val first = weekDays.first().date
        val last = weekDays.last().date
        "${TimeFormatters.formatDayMonthShort(first)} – ${TimeFormatters.formatDayMonthShort(last)}"
    }

    val fastingColor = MaterialTheme.colorScheme.primary
    val eatingColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.78f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val goalLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    val dividerColor = MaterialTheme.colorScheme.surfaceContainerLow

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Progreso semanal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = weekRangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (metCount > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (metCount > 0) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$metCount/7 metas",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (metCount > 0) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            // Legend
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LegendSwatchItem(color = fastingColor, label = "Ayuno")
                LegendSwatchItem(color = eatingColor, label = "Comida")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = fastingColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Objetivo cumplido",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (goalHours in 1..23) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(modifier = Modifier.width(14.dp).height(2.dp)) {
                            drawLine(
                                color = goalLineColor,
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Meta ${goalHours}h",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Stacked bar chart (Monday..Sunday)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Y-axis scale aligned to the bar area
                Column(
                    modifier = Modifier
                        .padding(top = CHART_TOP_STATUS_HEIGHT + CHART_TOP_GAP)
                        .width(28.dp)
                        .height(CHART_BAR_AREA_HEIGHT),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "24h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "12h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "0h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box(modifier = Modifier.weight(1f)) {
                    // Horizontal grid & goal reference line
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = CHART_TOP_STATUS_HEIGHT + CHART_TOP_GAP)
                            .height(CHART_BAR_AREA_HEIGHT)
                    ) {
                        val lineStroke = 1.dp.toPx()
                        // 24h, 12h, 0h grid lines
                        listOf(0f, 0.5f, 1f).forEach { fraction ->
                            val y = size.height * fraction
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = lineStroke
                            )
                        }

                        // Dashed goal line (if goal <= 23h)
                        if (goalHours in 1..23) {
                            val goalY = size.height * (1f - (goalHours.toFloat() / 24f))
                            drawLine(
                                color = goalLineColor,
                                start = Offset(0f, goalY),
                                end = Offset(size.width, goalY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { day ->
                            val isSelected = day.date == selectedDay.date
                            val statusDescription = when (day.goalStatus) {
                                WeeklyGoalStatus.MET -> "objetivo cumplido"
                                WeeklyGoalStatus.MISSED -> "objetivo no cumplido"
                                WeeklyGoalStatus.IN_PROGRESS -> "en curso"
                                WeeklyGoalStatus.NONE -> "sin datos"
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .semantics {
                                        contentDescription =
                                            "${TimeFormatters.formatDayOfWeekAndDate(day.date)}: " +
                                                "ayuno ${TimeFormatters.formatHoursMinutes(day.fastingHours)}, " +
                                                "comida ${TimeFormatters.formatHoursMinutes(day.eatingHours)}, " +
                                                statusDescription
                                    }
                                    .clickable { selectedDate = day.date }
                            ) {
                                // Goal status icon above bar
                                Box(
                                    modifier = Modifier.height(CHART_TOP_STATUS_HEIGHT),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (day.goalStatus) {
                                        WeeklyGoalStatus.MET -> Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = fastingColor,
                                            modifier = Modifier.size(16.dp)
                                        )

                                        WeeklyGoalStatus.MISSED -> Icon(
                                            imageVector = Icons.Rounded.HighlightOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(15.dp)
                                        )

                                        WeeklyGoalStatus.IN_PROGRESS -> Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = fastingColor.copy(alpha = 0.7f),
                                            modifier = Modifier.size(15.dp)
                                        )

                                        WeeklyGoalStatus.NONE -> Spacer(modifier = Modifier.size(15.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.height(CHART_TOP_GAP))

                                // Stacked vertical bar
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(CHART_BAR_AREA_HEIGHT)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(trackColor)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = fastingColor,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    if (day.hasData) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val fastingFraction = (day.fastingHours.toFloat() / 24f).coerceIn(0f, 1f)
                                            val eatingFraction = (day.eatingHours.toFloat() / 24f)
                                                .coerceIn(0f, (1f - fastingFraction).coerceAtLeast(0f))

                                            val fastingHeight = size.height * fastingFraction
                                            val eatingHeight = size.height * eatingFraction

                                            if (fastingHeight > 0f) {
                                                drawRect(
                                                    color = fastingColor,
                                                    topLeft = Offset(0f, size.height - fastingHeight),
                                                    size = Size(size.width, fastingHeight)
                                                )
                                            }

                                            if (eatingHeight > 0f) {
                                                val eatingTop = size.height - fastingHeight - eatingHeight
                                                drawRect(
                                                    color = eatingColor,
                                                    topLeft = Offset(0f, eatingTop),
                                                    size = Size(size.width, eatingHeight)
                                                )
                                            }

                                            if (fastingHeight > 0f && eatingHeight > 0f) {
                                                val seamY = size.height - fastingHeight
                                                drawLine(
                                                    color = dividerColor,
                                                    start = Offset(0f, seamY),
                                                    end = Offset(size.width, seamY),
                                                    strokeWidth = 1.dp.toPx()
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(CHART_BOTTOM_GAP))

                                // Day abbreviation pill
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = CHART_DAY_LABEL_HEIGHT)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            when {
                                                day.isToday -> MaterialTheme.colorScheme.primaryContainer
                                                isSelected -> MaterialTheme.colorScheme.secondaryContainer
                                                else -> Color.Transparent
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.dayLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (day.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            day.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                            isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected day detail strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val dayTitle = if (selectedDay.isToday) {
                            "Hoy · ${TimeFormatters.formatDayOfWeekAndDate(selectedDay.date)}"
                        } else {
                            TimeFormatters.formatDayOfWeekAndDate(selectedDay.date)
                        }
                        Text(
                            text = dayTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (selectedDay.hasData) {
                                "Ayuno: ${TimeFormatters.formatHoursMinutes(selectedDay.fastingHours)}  ·  Comida: ${TimeFormatters.formatHoursMinutes(selectedDay.eatingHours)}"
                            } else {
                                "Sin actividad registrada este día"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val (badgeText, badgeContainer, badgeContent) = when (selectedDay.goalStatus) {
                        WeeklyGoalStatus.MET -> Triple(
                            "Meta cumplida",
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        WeeklyGoalStatus.MISSED -> Triple(
                            "No cumplida",
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        WeeklyGoalStatus.IN_PROGRESS -> Triple(
                            "En curso",
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.onSecondaryContainer
                        )

                        WeeklyGoalStatus.NONE -> Triple(
                            "Sin datos",
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeContainer
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeContent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSwatchItem(
    color: Color,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
fun WeeklyProgressChartCardPreview() {
    val monday = LocalDate.of(2026, 12, 7)
    val sampleDays = listOf(
        DailyWeekProgress(monday, "L", 16.5, 7.5, WeeklyGoalStatus.MET, isToday = false, hasData = true),
        DailyWeekProgress(monday.plusDays(1), "M", 13.0, 11.0, WeeklyGoalStatus.MISSED, isToday = false, hasData = true),
        DailyWeekProgress(monday.plusDays(2), "X", 18.0, 6.0, WeeklyGoalStatus.MET, isToday = false, hasData = true),
        DailyWeekProgress(monday.plusDays(3), "J", 16.0, 8.0, WeeklyGoalStatus.MET, isToday = false, hasData = true),
        DailyWeekProgress(monday.plusDays(4), "V", 14.5, 2.0, WeeklyGoalStatus.IN_PROGRESS, isToday = true, hasData = true),
        DailyWeekProgress(monday.plusDays(5), "S", 0.0, 0.0, WeeklyGoalStatus.NONE, isToday = false, hasData = false),
        DailyWeekProgress(monday.plusDays(6), "D", 0.0, 0.0, WeeklyGoalStatus.NONE, isToday = false, hasData = false)
    )
    DanjikiTheme {
        Surface {
            WeeklyProgressChartCard(
                weekDays = sampleDays,
                goalHours = 16,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
