package com.example.danjiki.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.danjiki.R
import com.example.danjiki.model.AccentPalette
import com.example.danjiki.model.AppSettings
import com.example.danjiki.model.DefaultMetabolicPhases
import com.example.danjiki.model.FastingRingColorMode
import com.example.danjiki.model.FastingRingStyle
import com.example.danjiki.model.MetabolicPhase
import com.example.danjiki.model.ThemeMode
import com.example.danjiki.notifications.FastingNotificationHelper
import com.example.danjiki.ui.components.FastingRingStyleMiniPreview
import com.example.danjiki.ui.theme.DanjikiTheme
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val PHASE_COLOR_OPTIONS = listOf(
    0xFF42A5F5L,
    0xFF26A69AL,
    0xFF66BB6AL,
    0xFFFFA726L,
    0xFFEF5350L,
    0xFFAB47BCL,
    0xFF5C6BC0L,
    0xFFEC407AL
)

private val RING_COLOR_OPTIONS = listOf(
    0xFF00897BL to "Esmeralda",
    0xFF26A69AL to "Turquesa",
    0xFF42A5F5L to "Azul cielo",
    0xFF0277BDL to "Océano",
    0xFF3949ABL to "Índigo",
    0xFF7E57C2L to "Violeta",
    0xFFAB47BCL to "Púrpura",
    0xFFEC407AL to "Rosa",
    0xFFEF5350L to "Coral",
    0xFFFF7043L to "Naranja",
    0xFFFFA726L to "Ámbar",
    0xFF66BB6AL to "Verde"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    phases: List<MetabolicPhase>,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateAccentPalette: (AccentPalette) -> Unit,
    onUpdateFastingRingColorMode: (FastingRingColorMode) -> Unit,
    onUpdateCustomFastingRingColor: (Long) -> Unit,
    onUpdateFastingRingStyle: (FastingRingStyle) -> Unit,
    onUpdateNotifyGoal: (Boolean) -> Unit,
    onUpdateNotifyPhases: (Boolean) -> Unit,
    onSavePhase: (MetabolicPhase) -> Unit,
    onDeletePhase: (String) -> Unit,
    onResetPhases: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(FastingNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    var editingPhase by remember { mutableStateOf<MetabolicPhase?>(null) }
    var isCreatingNewPhase by remember { mutableStateOf(false) }
    var showResetPhasesDialog by remember { mutableStateOf(false) }
    var showCustomRingColorDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Appearance section
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Apariencia y colores",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Tema",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val themeOptions = listOf(
                            ThemeMode.SYSTEM to "Sistema",
                            ThemeMode.LIGHT to "Claro",
                            ThemeMode.DARK to "Oscuro"
                        )
                        themeOptions.forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text(
                        text = "Color principal",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = settings.accentPalette == palette
                            val swatchColor = Color(palette.previewColorHex)
                            Surface(
                                onClick = { onUpdateAccentPalette(palette) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = palette.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Color del círculo de ayuno",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when (settings.fastingRingColorMode) {
                                    FastingRingColorMode.PHASE -> "Cambia automáticamente según la fase metabólica"
                                    FastingRingColorMode.THEME -> "Usa el color principal del tema"
                                    FastingRingColorMode.CUSTOM -> "Color fijo seleccionado (${formatHexRgb(settings.customFastingRingColorHex)})"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        MiniFastingRingPreview(
                            ringColorMode = settings.fastingRingColorMode,
                            customColorHex = settings.customFastingRingColorHex,
                            phases = phases,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ringModeOptions = listOf(
                            FastingRingColorMode.PHASE to "Según fase",
                            FastingRingColorMode.THEME to "Del tema",
                            FastingRingColorMode.CUSTOM to "Personalizado"
                        )
                        ringModeOptions.forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.fastingRingColorMode == mode,
                                onClick = { onUpdateFastingRingColorMode(mode) },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (settings.fastingRingColorMode == FastingRingColorMode.CUSTOM) {
                        val isPresetSelected = RING_COLOR_OPTIONS.any { (hex, _) ->
                            (hex and 0xFFFFFFL) == (settings.customFastingRingColorHex and 0xFFFFFFL)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            RING_COLOR_OPTIONS.forEach { (hex, label) ->
                                val isSelected = (settings.customFastingRingColorHex and 0xFFFFFFL) == (hex and 0xFFFFFFL)
                                val swatchColor = Color(hex)
                                val checkmarkTint = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics { contentDescription = "Color del círculo $label" }
                                        .clickable { onUpdateCustomFastingRingColor(hex) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                },
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = checkmarkTint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = { showCustomRingColorDialog = true },
                            shape = RoundedCornerShape(50),
                            color = if (!isPresetSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                if (!isPresetSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(settings.customFastingRingColorHex))
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                                shape = CircleShape
                                            )
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Colorize,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (!isPresetSelected) {
                                        "Color libre (${formatHexRgb(settings.customFastingRingColorHex)})"
                                    } else {
                                        "Elegir otro color..."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (!isPresetSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    val stylePreviewAccent = when (settings.fastingRingColorMode) {
                        FastingRingColorMode.PHASE -> phases.firstOrNull()?.let { Color(it.colorHex) }
                            ?: MaterialTheme.colorScheme.primary
                        FastingRingColorMode.THEME -> MaterialTheme.colorScheme.primary
                        FastingRingColorMode.CUSTOM -> Color(settings.customFastingRingColorHex)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Diseño del círculo de ayuno",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Cambia el estilo visual del anillo de progreso cuando quieras",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FastingRingStyle.entries.chunked(2).forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowStyles.forEach { style ->
                                    RingStyleOptionCard(
                                        style = style,
                                        selected = settings.fastingRingStyle == style,
                                        accentColor = stylePreviewAccent,
                                        onClick = { onUpdateFastingRingStyle(style) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notifications section
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Notificaciones locales",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!hasNotificationPermission) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Concede permiso de notificaciones para recibir avisos aunque cierres la app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                ) {
                                    Text("Permitir notificaciones")
                                }
                            }
                        }
                    }

                    NotificationToggleRow(
                        title = "Objetivo cumplido",
                        subtitle = "Te avisa al alcanzar tus horas meta de ayuno",
                        checked = settings.notifyGoalReached,
                        onCheckedChange = { enabled ->
                            if (enabled && !hasNotificationPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onUpdateNotifyGoal(enabled)
                        }
                    )

                    HorizontalDivider()

                    NotificationToggleRow(
                        title = "Cambios de fase metabólica",
                        subtitle = "Te avisa cuando tu cuerpo entra en una nueva etapa (ej. Cetosis, Autofagia)",
                        checked = settings.notifyPhaseChanges,
                        onCheckedChange = { enabled ->
                            if (enabled && !hasNotificationPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onUpdateNotifyPhases(enabled)
                        }
                    )
                }
            }
        }

        // Metabolic phases customization header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Fases metabólicas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showResetPhasesDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restaurar")
                    }
                    FilledTonalButton(
                        onClick = {
                            isCreatingNewPhase = true
                            editingPhase = MetabolicPhase(
                                id = UUID.randomUUID().toString(),
                                startHour = (phases.maxOfOrNull { it.startHour } ?: 0) + 6,
                                title = "",
                                subtitle = "",
                                description = "",
                                colorHex = PHASE_COLOR_OPTIONS.first()
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nueva")
                    }
                }
            }
        }

        items(phases.sortedBy { it.startHour }, key = { it.id }) { phase ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(phase.colorHex))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${phase.startHour}h · ${phase.title}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (phase.subtitle.isNotBlank()) {
                            Text(
                                text = phase.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            isCreatingNewPhase = false
                            editingPhase = phase
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar fase ${phase.title}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (phases.size > 1) {
                        IconButton(onClick = { onDeletePhase(phase.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar fase ${phase.title}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // About Danjiki card
        item {
            AboutDanjikiCard(
                onOpenUrl = { url ->
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                        context.startActivity(intent)
                    }
                }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    editingPhase?.let { phase ->
        PhaseEditorDialog(
            isNew = isCreatingNewPhase,
            initialPhase = phase,
            onDismiss = { editingPhase = null },
            onSave = { updated ->
                onSavePhase(updated)
                editingPhase = null
            }
        )
    }

    if (showResetPhasesDialog) {
        AlertDialog(
            onDismissRequest = { showResetPhasesDialog = false },
            title = { Text("Restaurar fases predeterminadas") },
            text = {
                Text("Se reemplazarán tus fases personalizadas por las 6 etapas metabólicas predeterminadas.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetPhases()
                        showResetPhasesDialog = false
                    }
                ) {
                    Text("Restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetPhasesDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showCustomRingColorDialog) {
        CustomRingColorDialog(
            initialColorHex = settings.customFastingRingColorHex,
            onDismiss = { showCustomRingColorDialog = false },
            onConfirm = { pickedHex ->
                onUpdateCustomFastingRingColor(pickedHex)
                showCustomRingColorDialog = false
            }
        )
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = title }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhaseEditorDialog(
    isNew: Boolean,
    initialPhase: MetabolicPhase,
    onDismiss: () -> Unit,
    onSave: (MetabolicPhase) -> Unit
) {
    var startHourText by remember(initialPhase) { mutableStateOf(initialPhase.startHour.toString()) }
    var title by remember(initialPhase) { mutableStateOf(initialPhase.title) }
    var subtitle by remember(initialPhase) { mutableStateOf(initialPhase.subtitle) }
    var description by remember(initialPhase) { mutableStateOf(initialPhase.description) }
    var selectedColorHex by remember(initialPhase) { mutableLongStateOf(initialPhase.colorHex) }

    val parsedHour = startHourText.toIntOrNull()
    val isValid = title.isNotBlank() && parsedHour != null && parsedHour in 0..168

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Nueva fase metabólica" else "Editar fase", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = startHourText,
                    onValueChange = { startHourText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Hora de inicio (ej. 16)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre de la fase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtítulo corto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Color de la fase",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PHASE_COLOR_OPTIONS.forEach { hex ->
                        val isSelected = selectedColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialPhase.copy(
                            startHour = (parsedHour ?: 0).coerceIn(0, 168),
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            description = description.trim(),
                            colorHex = selectedColorHex
                        )
                    )
                },
                enabled = isValid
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
}

@Composable
private fun MiniFastingRingPreview(
    ringColorMode: FastingRingColorMode,
    customColorHex: Long,
    phases: List<MetabolicPhase>,
    modifier: Modifier = Modifier,
    strokeWidthDp: Dp = 5.5.dp
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val themePrimary = MaterialTheme.colorScheme.primary
    val dotOutlineColor = MaterialTheme.colorScheme.surfaceContainerLow

    Canvas(modifier = modifier) {
        val strokePx = strokeWidthDp.toPx()
        val radius = (size.minDimension - strokePx) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val arcTopLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        val totalSweep = 260f
        if (ringColorMode == FastingRingColorMode.PHASE && phases.size >= 2) {
            val previewColors = phases.take(4).map { Color(it.colorHex) }
            val segmentSweep = totalSweep / previewColors.size
            previewColors.forEachIndexed { index, color ->
                drawArc(
                    color = color,
                    startAngle = -90f + index * segmentSweep,
                    sweepAngle = segmentSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        } else {
            val activeColor = when (ringColorMode) {
                FastingRingColorMode.PHASE -> phases.firstOrNull()?.let { Color(it.colorHex) } ?: themePrimary
                FastingRingColorMode.THEME -> themePrimary
                FastingRingColorMode.CUSTOM -> Color(customColorHex)
            }
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val tipRad = (-90.0 + totalSweep) * PI / 180.0
            val tipOffset = Offset(
                x = center.x + radius * cos(tipRad).toFloat(),
                y = center.y + radius * sin(tipRad).toFloat()
            )
            drawCircle(
                color = dotOutlineColor,
                radius = strokePx * 0.44f,
                center = tipOffset
            )
            drawCircle(
                color = activeColor,
                radius = strokePx * 0.26f,
                center = tipOffset
            )
        }
    }
}

@Composable
private fun CustomRingColorDialog(
    initialColorHex: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialHsv = remember(initialColorHex) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColorHex.toInt(), it) }
    }
    var hue by remember(initialColorHex) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialColorHex) { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(initialColorHex) { mutableFloatStateOf(initialHsv[2]) }

    val currentColorHex = remember(hue, saturation, brightness) {
        (AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)).toLong() and 0xFFFFFFFFL) or 0xFF000000L
    }
    var hexInput by remember(initialColorHex) {
        mutableStateOf(String.format(Locale.US, "%06X", initialColorHex and 0xFFFFFFL))
    }

    fun syncHexFromHsv(h: Float, s: Float, v: Float) {
        val hex = (AndroidColor.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFL)
        hexInput = String.format(Locale.US, "%06X", hex)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Color del círculo de ayuno",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MiniFastingRingPreview(
                        ringColorMode = FastingRingColorMode.CUSTOM,
                        customColorHex = currentColorHex,
                        phases = emptyList(),
                        strokeWidthDp = 10.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = formatHexRgb(currentColorHex),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase(Locale.US).filter { ch ->
                            ch in '0'..'9' || ch in 'A'..'F'
                        }.take(6)
                        hexInput = cleaned
                        if (cleaned.length == 6) {
                            cleaned.toLongOrNull(16)?.let { rgb ->
                                val parsedColor = (0xFF000000L or rgb).toInt()
                                val hsv = FloatArray(3)
                                AndroidColor.colorToHSV(parsedColor, hsv)
                                hue = hsv[0]
                                saturation = hsv[1]
                                brightness = hsv[2]
                            }
                        }
                    },
                    label = { Text("Código hexadecimal") },
                    prefix = { Text("#") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                ColorSliderRow(
                    label = "Tono",
                    valueText = "${hue.roundToInt()}°",
                    value = hue,
                    valueRange = 0f..360f,
                    onValueChange = {
                        hue = it
                        syncHexFromHsv(it, saturation, brightness)
                    }
                )

                ColorSliderRow(
                    label = "Saturación",
                    valueText = "${(saturation * 100).roundToInt()}%",
                    value = saturation,
                    valueRange = 0f..1f,
                    onValueChange = {
                        saturation = it
                        syncHexFromHsv(hue, it, brightness)
                    }
                )

                ColorSliderRow(
                    label = "Brillo",
                    valueText = "${(brightness * 100).roundToInt()}%",
                    value = brightness,
                    valueRange = 0f..1f,
                    onValueChange = {
                        brightness = it
                        syncHexFromHsv(hue, saturation, it)
                    }
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(currentColorHex) }) {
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

@Composable
private fun ColorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun formatHexRgb(colorHex: Long): String {
    return String.format(Locale.US, "#%06X", colorHex and 0xFFFFFFL)
}

@Composable
private fun RingStyleOptionCard(
    style: FastingRingStyle,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = modifier
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(16.dp)
            )
            .semantics { contentDescription = "Diseño ${style.displayName}: ${style.description}" }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center
            ) {
                FastingRingStyleMiniPreview(
                    style = style,
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxSize()
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = style.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = style.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    DanjikiTheme {
        Surface {
            SettingsScreen(
                settings = AppSettings(),
                phases = DefaultMetabolicPhases.phases,
                onUpdateThemeMode = {},
                onUpdateAccentPalette = {},
                onUpdateFastingRingColorMode = {},
                onUpdateCustomFastingRingColor = {},
                onUpdateFastingRingStyle = {},
                onUpdateNotifyGoal = {},
                onUpdateNotifyPhases = {},
                onSavePhase = {},
                onDeletePhase = {},
                onResetPhases = {}
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutDanjikiCard(
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Danjiki (断食)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Open Source · Sin publicidad · Sin rastreadores",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "Danjiki proviene del japonés y significa «ayuno». Es una app 100 % open source y privada: sin anuncios, sin permiso de internet y con todo tu historial guardado únicamente en tu dispositivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.akirasan_avatar),
                    contentDescription = "Foto de perfil de akirasan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            shape = CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Creada por akirasan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Blog y redes sociales",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuthorLinkChip(
                    label = "akirasan.es",
                    actionDescription = "Abrir blog https://akirasan.es",
                    onClick = { onOpenUrl("https://akirasan.es") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                AuthorLinkChip(
                    label = "@akirasan.maker",
                    actionDescription = "Abrir Instagram @akirasan.maker",
                    onClick = { onOpenUrl("https://www.instagram.com/akirasan.maker/") },
                    leadingIcon = {
                        InstagramGlyph(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                AuthorLinkChip(
                    label = "@akirasan",
                    actionDescription = "Abrir X @akirasan",
                    onClick = { onOpenUrl("https://x.com/akirasan") },
                    leadingIcon = {
                        XBrandGlyph(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthorLinkChip(
    label: String,
    actionDescription: String,
    onClick: () -> Unit,
    leadingIcon: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .semantics { contentDescription = actionDescription }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            leadingIcon()
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun InstagramGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 1.6.dp.toPx()
        val inset = stroke / 2f
        val rectSize = Size(size.width - stroke, size.height - stroke)
        drawRoundRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = rectSize,
            cornerRadius = CornerRadius(size.width * 0.28f, size.height * 0.28f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = color,
            radius = size.minDimension * 0.22f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = color,
            radius = size.minDimension * 0.07f,
            center = Offset(size.width * 0.74f, size.height * 0.26f)
        )
    }
}

@Composable
private fun XBrandGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val pad = size.minDimension * 0.14f
        val stroke = 1.8.dp.toPx()
        drawLine(
            color = color,
            start = Offset(pad, pad),
            end = Offset(size.width - pad, size.height - pad),
            strokeWidth = stroke * 1.25f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width - pad, pad),
            end = Offset(pad, size.height - pad),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
fun SettingsScreenCustomRingPreview() {
    DanjikiTheme {
        Surface {
            SettingsScreen(
                settings = AppSettings(
                    fastingRingColorMode = FastingRingColorMode.CUSTOM,
                    customFastingRingColorHex = 0xFF00897BL,
                    fastingRingStyle = FastingRingStyle.ASCII_DOTS
                ),
                phases = DefaultMetabolicPhases.phases,
                onUpdateThemeMode = {},
                onUpdateAccentPalette = {},
                onUpdateFastingRingColorMode = {},
                onUpdateCustomFastingRingColor = {},
                onUpdateFastingRingStyle = {},
                onUpdateNotifyGoal = {},
                onUpdateNotifyPhases = {},
                onSavePhase = {},
                onDeletePhase = {},
                onResetPhases = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AboutDanjikiCardPreview() {
    DanjikiTheme {
        Surface {
            AboutDanjikiCard(
                onOpenUrl = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
