package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BilsemQuestion
import com.example.domain.MirrorAxis
import com.example.domain.PuzzlePromptVisual
import com.example.ui.components.VisualTileRenderer
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCoralContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.viewmodel.GameSessionState

@Composable
fun GameScreen(
    state: GameSessionState,
    onSelectOption: (Int) -> Unit,
    onToggleHint: () -> Unit,
    onRevealSolution: () -> Unit,
    onSpeakQuestion: (String) -> Unit,
    onSkipMemoryStudy: () -> Unit,
    onNextOrFinish: () -> Unit,
    onExitConfirmed: () -> Unit
) {
    var showExitDialog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val question = state.currentQuestion

    BackHandler {
        showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.exit_dialog_title)) },
            text = { Text(stringResource(R.string.exit_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onExitConfirmed()
                    },
                    modifier = Modifier.testTag("exit_dialog_confirm_button")
                ) {
                    Text(stringResource(R.string.exit_confirm), color = CoralError)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showExitDialog = false },
                    modifier = Modifier.testTag("exit_dialog_cancel_button")
                ) {
                    Text(stringResource(R.string.exit_cancel))
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (question == null) return@Box

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameTopBar(
                currentStep = state.currentIndex + 1,
                totalSteps = state.questions.size,
                correctCount = state.correctCount,
                onCloseClick = { showExitDialog = true }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuestionHeaderCard(
                    question = question,
                    isMemoryStudyPhase = state.isMemoryStudyPhase,
                    showHint = state.showHint,
                    isAnswerRevealed = state.isAnswerRevealed,
                    onToggleHint = onToggleHint,
                    onRevealSolution = onRevealSolution,
                    onSpeakQuestion = { onSpeakQuestion(question.questionText) }
                )

                AnimatedVisibility(
                    visible = state.showHint && !state.isMemoryStudyPhase && !state.isAnswerRevealed,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = AmberContainer,
                        border = BorderStroke(1.5.dp, AmberSecondary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = AmberSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = question.hintText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = OnAmberContainer
                                )
                            }
                            OutlinedButton(
                                onClick = onRevealSolution,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("show_solution_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.show_solution),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                PuzzlePromptStage(
                    question = question,
                    isMemoryStudyPhase = state.isMemoryStudyPhase,
                    memoryCountdownProgress = state.memoryCountdownProgress,
                    onSkipMemoryStudy = onSkipMemoryStudy
                )

                if (!state.isMemoryStudyPhase) {
                    val labels = listOf("A", "B", "C", "D")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (row in 0 until 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (col in 0 until 2) {
                                    val optIdx = row * 2 + col
                                    val tile = question.options.getOrNull(optIdx)
                                    if (tile != null) {
                                        val isSelected = state.selectedOptionIndex == optIdx
                                        val isCorrectOption = optIdx == question.correctOptionIndex
                                        val scale by animateFloatAsState(
                                            targetValue = if (isSelected) 0.96f else 1f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "opt_scale"
                                        )

                                        val borderColor = when {
                                            !state.isAnswerRevealed -> MaterialTheme.colorScheme.outline
                                            isCorrectOption -> MintTertiary
                                            isSelected -> CoralError
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                        }
                                        val bgColor = when {
                                            !state.isAnswerRevealed -> MaterialTheme.colorScheme.surface
                                            isCorrectOption -> MintContainer
                                            isSelected -> CoralContainer
                                            else -> MaterialTheme.colorScheme.surface
                                        }

                                        Card(
                                            onClick = {
                                                if (!state.isAnswerRevealed) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelectOption(optIdx)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(126.dp)
                                                .scale(scale)
                                                .testTag("option_card_$optIdx"),
                                            shape = MaterialTheme.shapes.medium,
                                            colors = CardDefaults.cardColors(containerColor = bgColor),
                                            border = BorderStroke(
                                                width = if (state.isAnswerRevealed && (isCorrectOption || isSelected)) 3.dp else 1.5.dp,
                                                color = borderColor
                                            ),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(8.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .size(26.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = labels[optIdx],
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }

                                                VisualTileRenderer(
                                                    tile = tile,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(10.dp)
                                                )

                                                if (state.isAnswerRevealed && isCorrectOption) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = MintTertiary,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .size(24.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Detailed Step-by-Step Solution Feedback Card
            AnimatedVisibility(
                visible = state.isAnswerRevealed,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val isCorrect = state.isCorrectSelection
                val textColor = if (isCorrect) OnMintContainer else OnCoralContainer
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isCorrect) MintContainer else CoralContainer,
                    border = BorderStroke(
                        1.5.dp,
                        if (isCorrect) MintTertiary else CoralError
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isCorrect) {
                                    stringResource(R.string.correct_cheer)
                                } else {
                                    stringResource(R.string.detailed_solution)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = textColor
                            )
                            IconButton(
                                onClick = {
                                    onSpeakQuestion(question.solutionSteps.joinToString(" "))
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("speak_solution_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.listen_solution),
                                    tint = textColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        question.solutionSteps.forEach { step ->
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor
                            )
                        }

                        Button(
                            onClick = onNextOrFinish,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("next_question_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCorrect) MintTertiary else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                text = if (state.currentIndex + 1 >= state.questions.size) {
                                    stringResource(R.string.finish_game)
                                } else {
                                    stringResource(R.string.next_question)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameTopBar(
    currentStep: Int,
    totalSteps: Int,
    correctCount: Int,
    onCloseClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = onCloseClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("game_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_back_button),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Soru $currentStep / $totalSteps",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            LinearProgressIndicator(
                progress = { currentStep.toFloat() / totalSteps.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = AmberContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = stringResource(R.string.cd_star_icon),
                    tint = AmberSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "$correctCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnAmberContainer
                )
            }
        }
    }
}

@Composable
private fun QuestionHeaderCard(
    question: BilsemQuestion,
    isMemoryStudyPhase: Boolean,
    showHint: Boolean,
    isAnswerRevealed: Boolean,
    onToggleHint: () -> Unit,
    onRevealSolution: () -> Unit,
    onSpeakQuestion: () -> Unit
) {
    val displayTitle = if (isMemoryStudyPhase) {
        stringResource(R.string.memory_watch_title)
    } else {
        question.questionText
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = question.category.containerColor
                    ) {
                        Text(
                            text = question.category.titleTr,
                            style = MaterialTheme.typography.labelMedium,
                            color = question.category.accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Seviye ${question.level}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(
                        onClick = onSpeakQuestion,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("speak_question_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.listen_button),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (!isMemoryStudyPhase && !isAnswerRevealed) {
                        FilledTonalIconButton(
                            onClick = onToggleHint,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (showHint) AmberSecondary else AmberContainer,
                                contentColor = if (showHint) Color.White else OnAmberContainer
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("hint_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = stringResource(R.string.hint_button),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onRevealSolution,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("header_solution_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = stringResource(R.string.show_solution),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun PuzzlePromptStage(
    question: BilsemQuestion,
    isMemoryStudyPhase: Boolean,
    memoryCountdownProgress: Float,
    onSkipMemoryStudy: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            when (val prompt = question.promptVisual) {
                is PuzzlePromptVisual.Sequence -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        prompt.items.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (item == null) AmberContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .border(
                                        width = if (item == null) 2.5.dp else 1.dp,
                                        color = if (item == null) AmberSecondary else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item != null) {
                                    VisualTileRenderer(
                                        tile = item,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp)
                                    )
                                } else {
                                    Text(
                                        text = "?",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = OnAmberContainer
                                    )
                                }
                            }
                        }
                    }
                }

                is PuzzlePromptVisual.Matrix -> {
                    val boardSize = if (prompt.size == 2) 190.dp else 228.dp
                    Column(
                        modifier = Modifier.size(boardSize),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (r in 0 until prompt.size) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (c in 0 until prompt.size) {
                                    val cell = prompt.cells[r * prompt.size + c]
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (cell == null) AmberContainer
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                            )
                                            .border(
                                                width = if (cell == null) 2.5.dp else 1.2.dp,
                                                color = if (cell == null) AmberSecondary else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(14.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (cell != null) {
                                            VisualTileRenderer(
                                                tile = cell,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(4.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "?",
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = OnAmberContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is PuzzlePromptVisual.PickOddOne -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = question.category.accentColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Aşağıdaki 4 şekli incele, kurala uymayan 1 tanesini seç!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is PuzzlePromptVisual.TargetTile -> {
                    Box(
                        modifier = Modifier
                            .size(156.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .border(
                                1.5.dp,
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(20.dp)
                            )
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VisualTileRenderer(tile = prompt.tile, modifier = Modifier.fillMaxSize())
                    }
                }

                is PuzzlePromptVisual.SymmetryPrompt -> {
                    val dashedColor = MaterialTheme.colorScheme.primary
                    if (prompt.axis == MirrorAxis.VERTICAL) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                    .padding(6.dp)
                            ) {
                                VisualTileRenderer(tile = prompt.source)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flip,
                                    contentDescription = null,
                                    tint = dashedColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Canvas(modifier = Modifier.size(width = 4.dp, height = 92.dp)) {
                                    drawLine(
                                        color = dashedColor,
                                        start = Offset(size.width / 2f, 0f),
                                        end = Offset(size.width / 2f, size.height),
                                        strokeWidth = 6f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AmberContainer)
                                    .border(2.5.dp, AmberSecondary, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "?",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = OnAmberContainer
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(106.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                    .padding(6.dp)
                            ) {
                                VisualTileRenderer(tile = prompt.source)
                            }
                            Canvas(modifier = Modifier.size(width = 132.dp, height = 4.dp)) {
                                drawLine(
                                    color = dashedColor,
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 6f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(106.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AmberContainer)
                                    .border(2.5.dp, AmberSecondary, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "?",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = OnAmberContainer
                                )
                            }
                        }
                    }
                }

                is PuzzlePromptVisual.MemoryPrompt -> {
                    if (isMemoryStudyPhase) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { memoryCountdownProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MintTertiary,
                                trackColor = MintContainer
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 230.dp, height = 154.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MintContainer.copy(alpha = 0.35f))
                                    .border(2.dp, MintTertiary, RoundedCornerShape(18.dp))
                                    .padding(8.dp)
                            ) {
                                VisualTileRenderer(tile = prompt.studyBoard)
                            }
                            Button(
                                onClick = onSkipMemoryStudy,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("memory_ready_button")
                            ) {
                                Text("Hazırım, Soruyu Göster!", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else if (prompt.recallBoard != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 220.dp, height = 148.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                                .padding(8.dp)
                        ) {
                            VisualTileRenderer(tile = prompt.recallBoard)
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = MintTertiary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.memory_recall_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is PuzzlePromptVisual.PartWholeQuilt -> {
                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (r in 0 until prompt.fullRows) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    for (c in 0 until prompt.fullCols) {
                                        val tileColor = prompt.cells[r * prompt.fullCols + c]
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(tileColor?.color ?: AmberContainer)
                                                .border(
                                                    width = if (tileColor == null) 2.dp else 1.dp,
                                                    color = if (tileColor == null) AmberSecondary else Color.White.copy(alpha = 0.45f),
                                                    shape = RoundedCornerShape(7.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (tileColor == null) {
                                                Text(
                                                    text = "?",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = OnAmberContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is PuzzlePromptVisual.VisualCipher -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Legend Row
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                prompt.legend.forEach { (src, code) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(modifier = Modifier.size(34.dp)) {
                                            VisualTileRenderer(tile = src)
                                        }
                                        Text(
                                            text = "=",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Box(modifier = Modifier.size(34.dp)) {
                                            VisualTileRenderer(tile = code)
                                        }
                                    }
                                }
                            }
                        }

                        // Target code sequence to decode
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            prompt.promptItems.forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                        .padding(6.dp)
                                ) {
                                    VisualTileRenderer(tile = item)
                                }
                            }
                            Text(
                                text = "→ ?",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
