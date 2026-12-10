package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BilsemQuestion
import com.example.ui.components.VisualTileRenderer
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCoralContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.viewmodel.GameSessionState

@Composable
fun ReviewScreen(
    state: GameSessionState,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    var onlyWrong by remember { mutableStateOf(false) }

    val indexedQuestions = remember(state.questions, state.userAnswersByIndex, onlyWrong) {
        state.questions.mapIndexed { idx, q ->
            idx to q
        }.filter { (idx, q) ->
            if (!onlyWrong) true
            else state.userAnswersByIndex[idx] != q.correctOptionIndex
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .tvFocusHighlight(cornerRadius = 12.dp)
                        .testTag("review_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_button)
                    )
                }
                Text(
                    text = stringResource(R.string.review_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = !onlyWrong,
                    onClick = { onlyWrong = false },
                    label = { Text("${stringResource(R.string.filter_all)} (${state.questions.size})") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .tvFocusHighlight(cornerRadius = 12.dp)
                        .testTag("review_filter_all")
                )
                val wrongCount = state.questions.indices.count { i ->
                    state.userAnswersByIndex[i] != state.questions[i].correctOptionIndex
                }
                FilterChip(
                    selected = onlyWrong,
                    onClick = { onlyWrong = true },
                    label = { Text("${stringResource(R.string.filter_wrong)} ($wrongCount)") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .tvFocusHighlight(cornerRadius = 12.dp)
                        .testTag("review_filter_wrong")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (indexedQuestions.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MintContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Tebrikler! Yanlış yaptığın soru yok, hepsini doğru çözdün!",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnMintContainer,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(indexedQuestions) { _, (origIdx, question) ->
                        val picked = state.userAnswersByIndex[origIdx]
                        SolvedQuestionCard(
                            number = origIdx + 1,
                            question = question,
                            pickedOptionIndex = picked,
                            onSpeakText = onSpeakText
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SolvedQuestionCard(
    number: Int,
    question: BilsemQuestion,
    pickedOptionIndex: Int?,
    onSpeakText: (String) -> Unit
) {
    val labels = listOf("A", "B", "C", "D")
    val isCorrect = pickedOptionIndex == question.correctOptionIndex

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = question.category.containerColor
                    ) {
                        Text(
                            text = "#$number · ${question.category.titleTr}",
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
                            text = question.difficulty.labelTr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (question.examStyleTag != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AmberContainer
                        ) {
                            Text(
                                text = question.examStyleTag,
                                style = MaterialTheme.typography.labelMedium,
                                color = OnAmberContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (pickedOptionIndex != null) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = if (isCorrect) MintTertiary else CoralError,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = question.questionText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Show puzzle prompt (for memory questions in review/study mode, render study board directly!)
            PuzzlePromptStage(
                question = question,
                isMemoryStudyPhase = question.promptVisual is com.example.domain.PuzzlePromptVisual.MemoryPrompt,
                memoryCountdownProgress = 1f,
                onSkipMemoryStudy = {}
            )

            // Options Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                question.options.forEachIndexed { optIdx, tile ->
                    val isRight = optIdx == question.correctOptionIndex
                    val isUserPick = optIdx == pickedOptionIndex
                    val bg = when {
                        isRight -> MintContainer
                        isUserPick -> CoralContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    }
                    val border = when {
                        isRight -> MintTertiary
                        isUserPick -> CoralError
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(if (isRight || isUserPick) 2.dp else 1.dp, border)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            Text(
                                text = labels[optIdx],
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isRight) OnMintContainer
                                else if (isUserPick) OnCoralContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.TopStart).padding(2.dp)
                            )
                            VisualTileRenderer(
                                tile = tile,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }

            // Step-by-step Solution Block
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MintContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MintTertiary.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.detailed_solution),
                            style = MaterialTheme.typography.titleMedium,
                            color = OnMintContainer
                        )
                        IconButton(
                            onClick = { onSpeakText(question.solutionSteps.joinToString(" ")) },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusHighlight(cornerRadius = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.listen_solution),
                                tint = OnMintContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    question.solutionSteps.forEach { step ->
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnMintContainer
                        )
                    }
                }
            }
        }
    }
}
