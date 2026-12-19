package com.example.danjiki.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.FastingRecord
import com.example.danjiki.model.FastingStats
import com.example.danjiki.model.HistoryMonthGroup
import com.example.danjiki.model.HistoryYearGroup
import com.example.danjiki.model.SessionMode
import com.example.danjiki.ui.components.DateTimeEditDialog
import com.example.danjiki.ui.components.EditableTimestampRow
import com.example.danjiki.ui.components.WeeklyProgressChartCard
import com.example.danjiki.ui.theme.DanjikiTheme
import com.example.danjiki.util.TimeFormatters
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    records: List<FastingRecord>,
    stats: FastingStats,
    defaultGoalHours: Int,
    onAddManualRecord: (startMillis: Long, endMillis: Long, goalHours: Int, note: String) -> Unit,
    onUpdateRecord: (FastingRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onImportJson: (Uri) -> Unit,
    onExportJson: (Uri) -> Unit,
    modifier: Modifier = Modifier,
    activeSession: ActiveSession = ActiveSession(),
    nowMillis: Long = System.currentTimeMillis()
) {
    var editingRecord by remember { mutableStateOf<FastingRecord?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var recordToDelete by remember { mutableStateOf<FastingRecord?>(null) }

    val nowMinuteMillis = (nowMillis / 60_000L) * 60_000L
    val weekProgress = remember(records, activeSession, defaultGoalHours, nowMinuteMillis) {
        TimeFormatters.computeCurrentWeekProgress(
            records = records,
            activeSession = activeSession,
            defaultGoalHours = defaultGoalHours,
            nowMillis = nowMinuteMillis
        )
    }

    val yearGroups = remember(records) {
        TimeFormatters.groupRecordsByYearAndMonth(records)
    }
    val mostRecentYear = yearGroups.firstOrNull()?.year
    val mostRecentYearMonth = yearGroups.firstOrNull()?.months?.firstOrNull()?.yearMonth
    val yearExpandOverrides = remember { mutableStateMapOf<Int, Boolean>() }
    val monthExpandOverrides = remember { mutableStateMapOf<YearMonth, Boolean>() }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportJson(uri)
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportJson(uri)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Estadísticas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        icon = Icons.Rounded.History,
                        label = "Ayunos registrados",
                        value = "${stats.totalFasts}",
                        supporting = "${stats.completedGoals} metas cumplidas",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        icon = Icons.Rounded.QueryStats,
                        label = "Promedio",
                        value = TimeFormatters.formatHoursMinutes(stats.averageFastingHours),
                        supporting = "Total: ${TimeFormatters.formatHoursMinutes(stats.totalFastingHours)}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        icon = Icons.Rounded.EmojiEvents,
                        label = "Más largo",
                        value = TimeFormatters.formatHoursMinutes(stats.longestFastingHours),
                        supporting = "Tu récord personal",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "Racha actual",
                        value = "${stats.currentStreak} ${if (stats.currentStreak == 1) "día" else "días"}",
                        supporting = "Días seguidos",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            WeeklyProgressChartCard(
                weekDays = weekProgress,
                goalHours = defaultGoalHours
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Historial",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Añadir manual")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importar JSON")
                }

                OutlinedButton(
                    onClick = {
                        val fileName = "danjiki_historial_${LocalDate.now()}.json"
                        createDocumentLauncher.launch(fileName)
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportar JSON")
                }
            }
        }

        if (records.isEmpty()) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Aún no hay ayunos guardados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Cuando termines tu primer ayuno o añadas uno manualmente, aparecerá aquí con su duración exacta.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            yearGroups.forEach { yearGroup ->
                val isYearExpanded = yearExpandOverrides[yearGroup.year] ?: (yearGroup.year == mostRecentYear)
                item(key = "year_${yearGroup.year}") {
                    YearGroupHeader(
                        yearGroup = yearGroup,
                        expanded = isYearExpanded,
                        onToggle = { yearExpandOverrides[yearGroup.year] = !isYearExpanded }
                    )
                }
                if (isYearExpanded) {
                    yearGroup.months.forEach { monthGroup ->
                        val isMonthExpanded = monthExpandOverrides[monthGroup.yearMonth]
                            ?: (monthGroup.yearMonth == mostRecentYearMonth)
                        item(key = "month_${monthGroup.yearMonth}") {
                            MonthGroupHeader(
                                monthGroup = monthGroup,
                                expanded = isMonthExpanded,
                                onToggle = { monthExpandOverrides[monthGroup.yearMonth] = !isMonthExpanded }
                            )
                        }
                        if (isMonthExpanded) {
                            items(monthGroup.records, key = { "record_${it.id}" }) { record ->
                                FastingRecordCard(
                                    record = record,
                                    onEdit = { editingRecord = record },
                                    onDelete = { recordToDelete = record }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        val now = System.currentTimeMillis()
        val defaultStart = now - defaultGoalHours * 3_600_000L
        RecordEditorDialog(
            title = "Añadir ayuno manual",
            initialStartMillis = defaultStart,
            initialEndMillis = now,
            initialGoalHours = defaultGoalHours,
            initialNote = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { start, end, goal, note ->
                onAddManualRecord(start, end, goal, note)
                showAddDialog = false
            }
        )
    }

    editingRecord?.let { record ->
        RecordEditorDialog(
            title = "Editar ayuno",
            initialStartMillis = record.startTimeMillis,
            initialEndMillis = record.endTimeMillis,
            initialGoalHours = record.goalHours,
            initialNote = record.note,
            onDismiss = { editingRecord = null },
            onConfirm = { start, end, goal, note ->
                onUpdateRecord(
                    record.copy(
                        startTimeMillis = start,
                        endTimeMillis = end,
                        goalHours = goal,
                        note = note
                    )
                )
                editingRecord = null
            }
        )
    }

    recordToDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text("Eliminar registro") },
            text = {
                Text(
                    "¿Seguro que quieres eliminar el ayuno de ${TimeFormatters.formatDurationHoursMinutes(record.durationMillis)} del ${TimeFormatters.formatDateHeader(record.startTimeMillis)}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRecord(record.id)
                        recordToDelete = null
                    }
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    label: String,
    value: String,
    supporting: String,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FastingRecordCard(
    record: FastingRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = TimeFormatters.formatDateHeader(record.startTimeMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = TimeFormatters.formatDurationHoursMinutes(record.durationMillis),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "(${TimeFormatters.formatDurationHMS(record.durationMillis)})",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val recordDateDesc = TimeFormatters.formatDateTimeShort(record.startTimeMillis)
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar ayuno de $recordDateDesc",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar ayuno de $recordDateDesc",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${TimeFormatters.formatDateTimeShort(record.startTimeMillis)}  →  ${TimeFormatters.formatDateTimeShort(record.endTimeMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (record.goalReached) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (record.goalReached) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = "Meta ${record.goalHours}h",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (record.goalReached) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            if (record.note.isNotBlank()) {
                Text(
                    text = record.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecordEditorDialog(
    title: String,
    initialStartMillis: Long,
    initialEndMillis: Long,
    initialGoalHours: Int,
    initialNote: String,
    onDismiss: () -> Unit,
    onConfirm: (startMillis: Long, endMillis: Long, goalHours: Int, note: String) -> Unit
) {
    var startMillis by remember(initialStartMillis) { mutableLongStateOf(initialStartMillis) }
    var endMillis by remember(initialEndMillis) { mutableLongStateOf(initialEndMillis) }
    var goalSlider by remember(initialGoalHours) { mutableFloatStateOf(initialGoalHours.toFloat()) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var editingStart by remember { mutableStateOf(false) }
    var editingEnd by remember { mutableStateOf(false) }

    val goalHours = goalSlider.roundToInt().coerceIn(1, 96)
    val durationMillis = (endMillis - startMillis).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Duración: ${TimeFormatters.formatDurationHMS(durationMillis)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                EditableTimestampRow(
                    label = "Inicio",
                    value = TimeFormatters.formatDateTimeShort(startMillis),
                    onClick = { editingStart = true }
                )

                EditableTimestampRow(
                    label = "Fin",
                    value = TimeFormatters.formatDateTimeShort(endMillis),
                    onClick = { editingEnd = true }
                )

                Column {
                    Text(
                        text = "Meta del ayuno: ${goalHours}h",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = goalSlider,
                        onValueChange = { goalSlider = it },
                        valueRange = 1f..72f
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota opcional") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(startMillis, endMillis, goalHours, note) },
                enabled = endMillis > startMillis
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )

    if (editingStart) {
        DateTimeEditDialog(
            title = "Editar inicio",
            initialTimeMillis = startMillis,
            maxTimeMillis = (endMillis - 60_000L).coerceAtLeast(0L),
            onDismiss = { editingStart = false },
            onConfirm = {
                startMillis = it
                editingStart = false
            }
        )
    }

    if (editingEnd) {
        DateTimeEditDialog(
            title = "Editar fin",
            initialTimeMillis = endMillis,
            minTimeMillis = startMillis + 60_000L,
            maxTimeMillis = System.currentTimeMillis(),
            onDismiss = { editingEnd = false },
            onConfirm = {
                endMillis = it
                editingEnd = false
            }
        )
    }
}

@Composable
private fun YearGroupHeader(
    yearGroup: HistoryYearGroup,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val fastsLabel = if (yearGroup.totalFasts == 1) "1 ayuno" else "${yearGroup.totalFasts} ayunos"
    val goalsLabel = if (yearGroup.completedGoals == 1) "1 meta" else "${yearGroup.completedGoals} metas"

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = yearGroup.year.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$fastsLabel · $goalsLabel · Prom. ${TimeFormatters.formatHoursMinutes(yearGroup.averageFastingHours)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Contraer año ${yearGroup.year}" else "Expandir año ${yearGroup.year}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonthGroupHeader(
    monthGroup: HistoryMonthGroup,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val fastsCount = monthGroup.records.size
    val fastsLabel = if (fastsCount == 1) "1 ayuno" else "$fastsCount ayunos"
    val goalsLabel = if (monthGroup.completedGoals == 1) "1 meta" else "${monthGroup.completedGoals} metas"

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = monthGroup.monthLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$fastsLabel · $goalsLabel · ${TimeFormatters.formatHoursMinutes(monthGroup.totalFastingHours)} totales",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Contraer ${monthGroup.monthLabel}" else "Expandir ${monthGroup.monthLabel}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 1280)
@Composable
fun HistoryScreenPreview() {
    val zone = ZoneId.systemDefault()
    val friday = LocalDate.of(2026, 12, 11)
    val now = friday.atTime(16, 30).atZone(zone).toInstant().toEpochMilli()
    val sampleRecords = listOf(
        FastingRecord(
            id = 1,
            startTimeMillis = friday.minusDays(1).atTime(20, 0).atZone(zone).toInstant().toEpochMilli(),
            endTimeMillis = friday.atTime(13, 0).atZone(zone).toInstant().toEpochMilli(),
            goalHours = 16,
            note = "Muy buena energía durante la mañana."
        ),
        FastingRecord(
            id = 2,
            startTimeMillis = friday.minusDays(2).atTime(20, 0).atZone(zone).toInstant().toEpochMilli(),
            endTimeMillis = friday.minusDays(1).atTime(14, 0).atZone(zone).toInstant().toEpochMilli(),
            goalHours = 16,
            note = ""
        ),
        FastingRecord(
            id = 3,
            startTimeMillis = friday.minusDays(3).atTime(21, 0).atZone(zone).toInstant().toEpochMilli(),
            endTimeMillis = friday.minusDays(2).atTime(11, 0).atZone(zone).toInstant().toEpochMilli(),
            goalHours = 16,
            note = ""
        ),
        FastingRecord(
            id = 4,
            startTimeMillis = LocalDate.of(2026, 11, 20).atTime(20, 0).atZone(zone).toInstant().toEpochMilli(),
            endTimeMillis = LocalDate.of(2026, 11, 21).atTime(12, 30).atZone(zone).toInstant().toEpochMilli(),
            goalHours = 16,
            note = ""
        ),
        FastingRecord(
            id = 5,
            startTimeMillis = LocalDate.of(2025, 12, 15).atTime(20, 0).atZone(zone).toInstant().toEpochMilli(),
            endTimeMillis = LocalDate.of(2025, 12, 16).atTime(13, 0).atZone(zone).toInstant().toEpochMilli(),
            goalHours = 16,
            note = ""
        )
    )
    DanjikiTheme {
        Surface {
            HistoryScreen(
                records = sampleRecords,
                stats = TimeFormatters.computeStats(sampleRecords),
                defaultGoalHours = 16,
                activeSession = ActiveSession(
                    mode = SessionMode.EATING,
                    startTimeMillis = friday.atTime(13, 0).atZone(zone).toInstant().toEpochMilli(),
                    goalHours = 16
                ),
                nowMillis = now,
                onAddManualRecord = { _, _, _, _ -> },
                onUpdateRecord = {},
                onDeleteRecord = {},
                onImportJson = {},
                onExportJson = {}
            )
        }
    }
}
