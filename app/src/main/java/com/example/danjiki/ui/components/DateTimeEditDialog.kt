package com.example.danjiki.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.danjiki.util.TimeFormatters
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DateTimeEditDialog(
    title: String,
    initialTimeMillis: Long,
    minTimeMillis: Long? = null,
    maxTimeMillis: Long = System.currentTimeMillis(),
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val zoneId = ZoneId.systemDefault()
    val clampedInitial = initialTimeMillis.coerceIn(minTimeMillis ?: 0L, maxTimeMillis)
    var selectedMillis by remember(clampedInitial) { mutableLongStateOf(clampedInitial) }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedZdt = Instant.ofEpochMilli(selectedMillis).atZone(zoneId)
    val timePickerState = rememberTimePickerState(
        initialHour = selectedZdt.hour,
        initialMinute = selectedZdt.minute,
        is24Hour = true
    )

    // Sync timePickerState edits back into selectedMillis
    LaunchedEffect(timePickerState.hour, timePickerState.minute) {
        val currentZdt = Instant.ofEpochMilli(selectedMillis).atZone(zoneId)
        val updated = currentZdt.toLocalDate()
            .atTime(LocalTime.of(timePickerState.hour, timePickerState.minute))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        selectedMillis = updated
    }

    val isInvalidRange = (minTimeMillis != null && selectedMillis < minTimeMillis) ||
        selectedMillis > maxTimeMillis

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Fecha y hora elegida",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TimeFormatters.formatDateTimeShort(selectedMillis),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(onClick = { showDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Cambiar fecha"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Fecha")
                        }
                    }
                }

                Text(
                    text = "Ajuste rápido",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val quickOffsets = listOf(
                        "-15 min" to -15L * 60_000L,
                        "-30 min" to -30L * 60_000L,
                        "-1 hora" to -60L * 60_000L,
                        "-2 horas" to -120L * 60_000L
                    )
                    quickOffsets.forEach { (label, delta) ->
                        AssistChip(
                            onClick = {
                                val next = (selectedMillis + delta).coerceIn(
                                    minTimeMillis ?: 0L,
                                    maxTimeMillis
                                )
                                selectedMillis = next
                                val nextZdt = Instant.ofEpochMilli(next).atZone(zoneId)
                                timePickerState.hour = nextZdt.hour
                                timePickerState.minute = nextZdt.minute
                            },
                            label = { Text(label) }
                        )
                    }
                    AssistChip(
                        onClick = {
                            val now = maxTimeMillis
                            selectedMillis = now
                            val nowZdt = Instant.ofEpochMilli(now).atZone(zoneId)
                            timePickerState.hour = nowZdt.hour
                            timePickerState.minute = nowZdt.minute
                        },
                        label = { Text("Ahora") }
                    )
                }

                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hora exacta (24h)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TimeInput(state = timePickerState)

                if (isInvalidRange) {
                    Text(
                        text = if (selectedMillis > maxTimeMillis) {
                            "La hora no puede ser futura."
                        } else {
                            "La hora debe ser posterior al inicio."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMillis) },
                enabled = !isInvalidRange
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

    if (showDatePicker) {
        val currentLocalDate = Instant.ofEpochMilli(selectedMillis).atZone(zoneId).toLocalDate()
        val initialUtcMillis = currentLocalDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val pickedDate: LocalDate = Instant.ofEpochMilli(utcMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            val combined = pickedDate
                                .atTime(LocalTime.of(timePickerState.hour, timePickerState.minute))
                                .atZone(zoneId)
                                .toInstant()
                                .toEpochMilli()
                            selectedMillis = combined
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun FinishFastDialog(
    initialStartMillis: Long,
    initialEndMillis: Long,
    goalHours: Int,
    onDismiss: () -> Unit,
    onDiscardFast: () -> Unit,
    onConfirmFinish: (startMillis: Long, endMillis: Long, note: String) -> Unit
) {
    var startMillis by remember(initialStartMillis) { mutableLongStateOf(initialStartMillis) }
    var endMillis by remember(initialEndMillis) { mutableLongStateOf(initialEndMillis) }
    var note by remember { mutableStateOf("") }
    var editingStart by remember { mutableStateOf(false) }
    var editingEnd by remember { mutableStateOf(false) }

    val durationMillis = (endMillis - startMillis).coerceAtLeast(0L)
    val goalReached = durationMillis >= goalHours * 3_600_000L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Finalizar ayuno",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = TimeFormatters.formatDurationHMS(durationMillis),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (goalReached) {
                                "¡Objetivo de ${goalHours}h cumplido!"
                            } else {
                                "Objetivo actual: ${goalHours}h"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                EditableTimestampRow(
                    label = "Inicio del ayuno",
                    value = TimeFormatters.formatDateTimeShort(startMillis),
                    onClick = { editingStart = true }
                )

                EditableTimestampRow(
                    label = "Fin del ayuno",
                    value = TimeFormatters.formatDateTimeShort(endMillis),
                    onClick = { editingEnd = true }
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota opcional (cómo te sentiste)") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                TextButton(
                    onClick = onDiscardFast,
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(
                        text = "Descartar sin guardar",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmFinish(startMillis, endMillis, note) },
                enabled = endMillis > startMillis
            ) {
                Text("Guardar ayuno")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Seguir ayunando")
            }
        }
    )

    if (editingStart) {
        DateTimeEditDialog(
            title = "Editar inicio del ayuno",
            initialTimeMillis = startMillis,
            maxTimeMillis = (endMillis - 60_000L).coerceAtLeast(0L),
            onDismiss = { editingStart = false },
            onConfirm = { picked ->
                startMillis = picked
                editingStart = false
            }
        )
    }

    if (editingEnd) {
        DateTimeEditDialog(
            title = "Editar fin del ayuno",
            initialTimeMillis = endMillis,
            minTimeMillis = startMillis + 60_000L,
            maxTimeMillis = System.currentTimeMillis(),
            onDismiss = { editingEnd = false },
            onConfirm = { picked ->
                endMillis = picked
                editingEnd = false
            }
        )
    }
}

@Composable
fun EditableTimestampRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Editar $label",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
