package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.UpdateCheckResult
import com.example.domain.ExamSimulationMode
import com.example.ui.components.tvFocusHighlight
import com.example.ui.screens.BadgesScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.StudyBankScreen
import com.example.ui.theme.BilsemZekaTheme
import com.example.ui.viewmodel.BilsemViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ROUTE_HOME = "home"
private const val ROUTE_STUDY = "study"
private const val ROUTE_REPORT = "report"
private const val ROUTE_BADGES = "badges"
private const val ROUTE_GAME = "game"
private const val ROUTE_RESULT = "result"
private const val ROUTE_REVIEW = "review"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BilsemZekaTheme {
                BilsemApp()
            }
        }
    }
}

@Composable
fun BilsemApp(
    viewModel: BilsemViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val homeUiState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val studyState by viewModel.studyState.collectAsStateWithLifecycle()
    val parentReport by viewModel.parentReport.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val updateResult by viewModel.updateResult.collectAsStateWithLifecycle()
    val lastBackupMs by viewModel.lastBackupMs.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val errorLogs by viewModel.errorLogs.collectAsStateWithLifecycle()
    var showSettingsDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val json = viewModel.exportBackupJsonString()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (ok) "Öğrenci yedeği kaydedildi." else "Yedek dosyaya yazılamadı.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        }
                    }.getOrNull()
                }
                if (raw != null) {
                    viewModel.restoreFromBackupJson(raw)
                } else {
                    Toast.makeText(context, "Yedek dosyası okunamadı.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            settings = settingsState,
            updateResult = updateResult,
            lastBackupMs = lastBackupMs,
            backupStatus = backupStatus,
            errorLogs = errorLogs,
            onSelectFitMode = viewModel::setFitMode,
            onSetAutoSpeak = viewModel::setAutoSpeakQuestion,
            onSetAutoUpdate = viewModel::setAutoCheckUpdates,
            onSaveUpdateSourceAndCheck = viewModel::saveUpdateSourceAndCheck,
            onTriggerAutoBackup = viewModel::triggerAutoBackupNow,
            onRestoreLatestAutoBackup = viewModel::restoreLatestAutoBackup,
            onExportBackupFile = { exportBackupLauncher.launch("bilsem_zeka_yedek.json") },
            onImportBackupFile = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
            onClearErrorLogs = viewModel::clearErrorLogs,
            onDismiss = { showSettingsDialog = false }
        )
    }

    val showMainChrome = currentRoute == ROUTE_HOME ||
        currentRoute == ROUTE_STUDY ||
        currentRoute == ROUTE_REPORT ||
        currentRoute == ROUTE_BADGES

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showMainChrome && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_HOME,
                            onClick = { navigateTopTab(ROUTE_HOME) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_HOME) Icons.Rounded.SportsEsports
                                    else Icons.Outlined.SportsEsports,
                                    contentDescription = stringResource(R.string.nav_home)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_home)) },
                            modifier = Modifier
                                .tvFocusHighlight(cornerRadius = 14.dp)
                                .testTag("nav_home_tab")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_STUDY,
                            onClick = { navigateTopTab(ROUTE_STUDY) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_STUDY) Icons.Rounded.AutoStories
                                    else Icons.Outlined.AutoStories,
                                    contentDescription = stringResource(R.string.nav_study)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_study)) },
                            modifier = Modifier
                                .tvFocusHighlight(cornerRadius = 14.dp)
                                .testTag("nav_study_tab")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_REPORT,
                            onClick = { navigateTopTab(ROUTE_REPORT) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_REPORT) Icons.Rounded.Insights
                                    else Icons.Outlined.Insights,
                                    contentDescription = stringResource(R.string.nav_report)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_report)) },
                            modifier = Modifier
                                .tvFocusHighlight(cornerRadius = 14.dp)
                                .testTag("nav_report_tab")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_BADGES,
                            onClick = { navigateTopTab(ROUTE_BADGES) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_BADGES) Icons.Rounded.EmojiEvents
                                    else Icons.Outlined.EmojiEvents,
                                    contentDescription = stringResource(R.string.nav_badges)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_badges)) },
                            modifier = Modifier
                                .tvFocusHighlight(cornerRadius = 14.dp)
                                .testTag("nav_badges_tab")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (showMainChrome) innerPadding else PaddingValues())
            ) {
                if (showMainChrome && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_HOME,
                            onClick = { navigateTopTab(ROUTE_HOME) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_HOME) Icons.Rounded.SportsEsports
                                    else Icons.Outlined.SportsEsports,
                                    contentDescription = stringResource(R.string.nav_home)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_home)) },
                            modifier = Modifier
                                .tvFocusHighlight(cornerRadius = 14.dp)
                                .testTag("rail_home_tab")
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_STUDY,
                            onClick = { navigateTopTab(ROUTE_STUDY) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_STUDY) Icons.Rounded.AutoStories
                                    else Icons.Outlined.AutoStories,
                                    contentDescription = stringResource(R.string.nav_study)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_study)) },
                            modifier = Modifier
                                .tvFocusHighlight(cornerRadius = 14.dp)
                                .testTag("rail_study_tab")
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_REPORT,
                            onClick = { navigateTopTab(ROUTE_REPORT) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_REPORT) Icons.Rounded.Insights
                                    else Icons.Outlined.Insights,
                                    contentDescription = stringResource(R.string.nav_report)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_report)) },
                            modifier = Modifier
                                .tvFocusHighlight(cornerRadius = 14.dp)
                                .testTag("rail_report_tab")
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_BADGES,
                            onClick = { navigateTopTab(ROUTE_BADGES) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_BADGES) Icons.Rounded.EmojiEvents
                                    else Icons.Outlined.EmojiEvents,
                                    contentDescription = stringResource(R.string.nav_badges)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_badges)) },
                            modifier = Modifier
                                .tvFocusHighlight(cornerRadius = 14.dp)
                                .testTag("rail_badges_tab")
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = homeUiState,
                            updateAvailable = updateResult as? UpdateCheckResult.UpdateAvailable,
                            onSelectLevel = viewModel::selectCategoryLevel,
                            onSelectQuestionCount = viewModel::selectQuestionCount,
                            onSelectMixedDifficulty = viewModel::selectMixedDifficulty,
                            onSelectExamStage = viewModel::selectExamStage,
                            onSelectSimulationMode = viewModel::selectSimulationMode,
                            onOpenReport = { navigateTopTab(ROUTE_REPORT) },
                            onOpenSettings = {
                                viewModel.refreshDiagnostics()
                                showSettingsDialog = true
                            },
                            onStartCategory = { category, level ->
                                viewModel.startCategoryGame(category, level)
                                navController.navigate(ROUTE_GAME)
                            },
                            onStartMixedExam = { pastOnly ->
                                viewModel.startMixedExam(pastOnly)
                                navController.navigate(ROUTE_GAME)
                            }
                        )
                    }

                    composable(ROUTE_STUDY) {
                        StudyBankScreen(
                            studyState = studyState,
                            onUpdateFilters = viewModel::updateStudyFilters,
                            onJumpToQuestionNumber = viewModel::jumpToStudyQuestionNumber,
                            onClearJump = viewModel::clearJumpedStudyQuestion,
                            onSpeakText = viewModel::speakQuestion,
                            onPracticeCategory = { category, lvl ->
                                viewModel.startCategoryGame(category, lvl)
                                navController.navigate(ROUTE_GAME)
                            }
                        )
                    }

                    composable(ROUTE_REPORT) {
                        ReportScreen(
                            report = parentReport,
                            lastBackupMs = lastBackupMs,
                            backupStatus = backupStatus,
                            onPracticeCategory = { category, lvl ->
                                viewModel.startCategoryGame(category, lvl)
                                navController.navigate(ROUTE_GAME)
                            },
                            onStartTimedExam = {
                                viewModel.startMixedExam(
                                    pastExamOnly = false,
                                    forceMode = ExamSimulationMode.REAL_EXAM_SIMULATION
                                )
                                navController.navigate(ROUTE_GAME)
                            },
                            onExportBackup = { exportBackupLauncher.launch("bilsem_zeka_yedek.json") },
                            onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                    }

                    composable(ROUTE_BADGES) {
                        BadgesScreen(uiState = homeUiState)
                    }

                    composable(ROUTE_GAME) {
                        GameScreen(
                            state = gameState,
                            fitMode = settingsState.fitMode,
                            onSelectOption = viewModel::selectAnswer,
                            onToggleHint = viewModel::toggleHint,
                            onRevealSolution = viewModel::revealSolutionForCurrentQuestion,
                            onSpeakQuestion = viewModel::speakQuestion,
                            onSkipMemoryStudy = viewModel::skipMemoryStudyPhase,
                            onSetTimerPaused = viewModel::setTimerPaused,
                            onAutoFinished = {
                                navController.navigate(ROUTE_RESULT) {
                                    popUpTo(ROUTE_GAME) { inclusive = true }
                                }
                            },
                            onNextOrFinish = {
                                viewModel.advanceOrFinish {
                                    navController.navigate(ROUTE_RESULT) {
                                        popUpTo(ROUTE_GAME) { inclusive = true }
                                    }
                                }
                            },
                            onExitConfirmed = {
                                navController.popBackStack(ROUTE_HOME, inclusive = false)
                            }
                        )
                    }

                    composable(ROUTE_RESULT) {
                        ResultScreen(
                            state = gameState,
                            onReviewSolutions = {
                                navController.navigate(ROUTE_REVIEW)
                            },
                            onPlayAgain = {
                                viewModel.replayLastSession()
                                navController.navigate(ROUTE_GAME) {
                                    popUpTo(ROUTE_RESULT) { inclusive = true }
                                }
                            },
                            onBackHome = {
                                navController.popBackStack(ROUTE_HOME, inclusive = false)
                            }
                        )
                    }

                    composable(ROUTE_REVIEW) {
                        ReviewScreen(
                            state = gameState,
                            onSpeakText = viewModel::speakQuestion,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
