package com.example.danjiki.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.danjiki.model.ActiveSession
import com.example.danjiki.model.DefaultMetabolicPhases
import com.example.danjiki.model.SessionMode
import com.example.danjiki.ui.FastingUiState
import com.example.danjiki.ui.components.CircularTimerRing
import com.example.danjiki.ui.components.CurrentMetabolicPhaseCard
import com.example.danjiki.ui.components.DateTimeEditDialog
import com.example.danjiki.ui.components.FinishFastDialog
import com.example.danjiki.ui.components.MetabolicPhasesTimeline
import com.example.danjiki.ui.theme.DanjikiTheme
import com.example.danjiki.util.TimeFormatters
import kotlin.math.roundToInt

private val QUICK_GOALS = listOf(12, 14, 16, 18, 20, 24, 36, 48)

@Composable
fun TimerScreen(
    uiState: FastingUiState,
    onStartFast: (startTimeMillis: Long, goalHours: Int) -> Unit,
    onFinishFast: (startTimeMillis: Long, endTimeMillis: Long, note: String, saveToHistory: Boolean) -> Unit,
    onEditActiveStartTime: (Long) -> Unit,
    onUpdateGoalHours: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditStartDialog by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showCustomGoalDialog by remember { mutableStateOf(false) }

    val session = uiState.activeSession
    val isFasting = session.mode == SessionMode.FASTING

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Quick goal selector row
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Objetivo de ayuno",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { showCustomGoalDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Personalizar (${session.goalHours}h)")
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(QUICK_GOALS) { hours ->
                        val label = if (hours < 24) "$hours:${24 - hours}" else "${hours}h"
                        FilterChip(
                            selected = session.goalHours == hours,
                            onClick = { onUpdateGoalHours(hours) },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (session.goalHours == hours) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }
        }

        // Main circular timer ring
        item {
            CircularTimerRing(
                mode = session.mode,
                elapsedMillis = uiState.elapsedMillis,
                goalHours = session.goalHours,
                progressFraction = uiState.progressFraction,
                currentPhase = uiState.currentPhase,
                phases = uiState.phases,
                ringColorMode = uiState.settings.fastingRingColorMode,
                customRingColorHex = uiState.settings.customFastingRingColorHex,
                ringStyle = uiState.settings.fastingRingStyle
            )
        }

        // Start & Goal timestamp cards (tappable to edit)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimestampInfoCard(
                    label = if (isFasting) "Inicio ayuno" else "Inicio comida",
                    value = TimeFormatters.formatDateTimeShort(session.startTimeMillis),
                    icon = Icons.Rounded.Edit,
                    onClick = { showEditStartDialog = true },
                    modifier = Modifier.weight(1f)
                )
                TimestampInfoCard(
                    label = if (isFasting) "Meta (${session.goalHours}h)" else "Próxima meta",
                    value = if (isFasting) {
                        TimeFormatters.formatDateTimeShort(uiState.estimatedEndTimeMillis)
                    } else {
                        "${session.goalHours} horas"
                    },
                    icon = Icons.Rounded.Flag,
                    onClick = { showCustomGoalDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Primary Start / End Fast button
        item {
            if (isFasting) {
                Button(
                    onClick = { showFinishDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Terminar ayuno",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = { onStartFast(System.currentTimeMillis(), session.goalHours) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Iniciar ayuno",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Current metabolic phase spotlight
        item {
            CurrentMetabolicPhaseCard(
                mode = session.mode,
                elapsedMillis = uiState.elapsedMillis,
                currentPhase = uiState.currentPhase,
                nextPhase = uiState.nextPhase
            )
        }

        // Full interactive metabolic timeline
        item {
            MetabolicPhasesTimeline(
                phases = uiState.phases,
                mode = session.mode,
                elapsedMillis = uiState.elapsedMillis,
                currentPhaseId = uiState.currentPhase?.id
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showEditStartDialog) {
        DateTimeEditDialog(
            title = if (isFasting) "Editar inicio del ayuno" else "Editar inicio de comida",
            initialTimeMillis = session.startTimeMillis,
            maxTimeMillis = System.currentTimeMillis(),
            onDismiss = { showEditStartDialog = false },
            onConfirm = { pickedMillis ->
                onEditActiveStartTime(pickedMillis)
                showEditStartDialog = false
            }
        )
    }

    if (showFinishDialog) {
        FinishFastDialog(
            initialStartMillis = session.startTimeMillis,
            initialEndMillis = System.currentTimeMillis(),
            goalHours = session.goalHours,
            onDismiss = { showFinishDialog = false },
            onDiscardFast = {
                onFinishFast(session.startTimeMillis, System.currentTimeMillis(), "", false)
                showFinishDialog = false
            },
            onConfirmFinish = { startMs, endMs, note ->
                onFinishFast(startMs, endMs, note, true)
                showFinishDialog = false
            }
        )
    }

    if (showCustomGoalDialog) {
        CustomGoalDialog(
            currentGoalHours = session.goalHours,
            onDismiss = { showCustomGoalDialog = false },
            onConfirm = { hours ->
                onUpdateGoalHours(hours)
                showCustomGoalDialog = false
            }
        )
    }
}

@Composable
private fun TimestampInfoCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CustomGoalDialog(
    currentGoalHours: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var sliderValue by remember(currentGoalHours) { mutableFloatStateOf(currentGoalHours.toFloat()) }
    val selectedHours = sliderValue.roundToInt().coerceIn(1, 96)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Duración del objetivo", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "$selectedHours horas",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (selectedHours < 24) {
                    Text(
                        text = "Esquema $selectedHours:${24 - selectedHours} (${24 - selectedHours}h de alimentación)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Ayuno prolongado (${selectedHours / 24}d ${selectedHours % 24}h)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 1f..96f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedHours) }) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun TimerScreenFastingPreview() {
    val now = System.currentTimeMillis()
    val start = now - (14 * 3_600_000L + 23 * 60_000L + 42_000L)
    DanjikiTheme {
        Surface {
            TimerScreen(
                uiState = FastingUiState(
                    activeSession = ActiveSession(
                        mode = SessionMode.FASTING,
                        startTimeMillis = start,
                        goalHours = 16
                    ),
                    nowMillis = now,
                    phases = DefaultMetabolicPhases.phases
                ),
                onStartFast = { _, _ -> },
                onFinishFast = { _, _, _, _ -> },
                onEditActiveStartTime = {},
                onUpdateGoalHours = {}
            )
        }
    }
}
