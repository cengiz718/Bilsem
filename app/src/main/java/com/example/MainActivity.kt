package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.tvFocusHighlight
import com.example.ui.screens.BadgesScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.StudyBankScreen
import com.example.ui.theme.BilsemZekaTheme
import com.example.ui.viewmodel.BilsemViewModel

private const val ROUTE_HOME = "home"
private const val ROUTE_STUDY = "study"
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
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()

    val showMainChrome = currentRoute == ROUTE_HOME ||
        currentRoute == ROUTE_STUDY ||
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
                            onSelectLevel = viewModel::selectCategoryLevel,
                            onSelectQuestionCount = viewModel::selectQuestionCount,
                            onSelectMixedDifficulty = viewModel::selectMixedDifficulty,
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

                    composable(ROUTE_BADGES) {
                        BadgesScreen(uiState = homeUiState)
                    }

                    composable(ROUTE_GAME) {
                        GameScreen(
                            state = gameState,
                            onSelectOption = viewModel::selectAnswer,
                            onToggleHint = viewModel::toggleHint,
                            onRevealSolution = viewModel::revealSolutionForCurrentQuestion,
                            onSpeakQuestion = viewModel::speakQuestion,
                            onSkipMemoryStudy = viewModel::skipMemoryStudyPhase,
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
