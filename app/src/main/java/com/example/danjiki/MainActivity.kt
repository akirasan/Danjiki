package com.example.danjiki

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.danjiki.ui.FastingViewModel
import com.example.danjiki.ui.screens.HistoryScreen
import com.example.danjiki.ui.screens.SettingsScreen
import com.example.danjiki.ui.screens.TimerScreen
import com.example.danjiki.ui.theme.DanjikiTheme
import kotlinx.coroutines.launch

private enum class AppDestination(val label: String, val icon: ImageVector) {
    TIMER("Ayuno", Icons.Rounded.Timer),
    HISTORY("Historial", Icons.Rounded.History),
    SETTINGS("Ajustes", Icons.Rounded.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DanjikiApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DanjikiApp(
    viewModel: FastingViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val destinations = AppDestination.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val currentDestination = destinations[pagerState.currentPage]
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    DanjikiTheme(
        themeMode = uiState.settings.themeMode,
        accentPalette = uiState.settings.accentPalette
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = when (currentDestination) {
                                AppDestination.TIMER -> "Danjiki"
                                AppDestination.HISTORY -> "Historial y estadísticas"
                                AppDestination.SETTINGS -> "Personalización"
                            },
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    destinations.forEachIndexed { index, destination ->
                        NavigationBarItem(
                            selected = pagerState.currentPage == index,
                            onClick = {
                                if (pagerState.currentPage != index) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { page ->
                when (destinations[page]) {
                    AppDestination.TIMER -> TimerScreen(
                        uiState = uiState,
                        onStartFast = { startMs, goal -> viewModel.startFast(startMs, goal) },
                        onFinishFast = { startMs, endMs, note, save ->
                            viewModel.finishFast(startMs, endMs, note, save)
                        },
                        onEditActiveStartTime = { viewModel.updateActiveStartTime(it) },
                        onUpdateGoalHours = { viewModel.updateGoalHours(it) }
                    )

                    AppDestination.HISTORY -> HistoryScreen(
                        records = uiState.history,
                        stats = uiState.stats,
                        defaultGoalHours = uiState.settings.defaultGoalHours,
                        activeSession = uiState.activeSession,
                        nowMillis = uiState.nowMillis,
                        onAddManualRecord = { start, end, goal, note ->
                            viewModel.addManualRecord(start, end, goal, note)
                        },
                        onUpdateRecord = { viewModel.updateRecord(it) },
                        onDeleteRecord = { viewModel.deleteRecord(it) },
                        onImportJson = { uri ->
                            viewModel.importHistoryFromUri(uri) { message ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        },
                        onExportJson = { uri ->
                            viewModel.exportHistoryToUri(uri) { message ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        }
                    )

                    AppDestination.SETTINGS -> SettingsScreen(
                        settings = uiState.settings,
                        phases = uiState.phases,
                        onUpdateThemeMode = { viewModel.updateThemeMode(it) },
                        onUpdateAccentPalette = { viewModel.updateAccentPalette(it) },
                        onUpdateFastingRingColorMode = { viewModel.updateFastingRingColorMode(it) },
                        onUpdateCustomFastingRingColor = { viewModel.updateCustomFastingRingColor(it) },
                        onUpdateFastingRingStyle = { viewModel.updateFastingRingStyle(it) },
                        onUpdateNotifyGoal = { viewModel.updateNotifyGoal(it) },
                        onUpdateNotifyPhases = { viewModel.updateNotifyPhases(it) },
                        onSavePhase = { viewModel.savePhase(it) },
                        onDeletePhase = { viewModel.deletePhase(it) },
                        onResetPhases = { viewModel.resetPhases() }
                    )
                }
            }
        }
    }
}
