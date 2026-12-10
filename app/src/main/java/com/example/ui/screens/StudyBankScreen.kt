package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BilsemCategory
import com.example.domain.DifficultyLevel
import com.example.domain.PuzzleGenerator
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.OnAmberContainer
import com.example.ui.viewmodel.StudyBankUiState
import kotlin.random.Random

@Composable
fun StudyBankScreen(
    studyState: StudyBankUiState,
    onUpdateFilters: (BilsemCategory?, DifficultyLevel?, Boolean, Int) -> Unit,
    onJumpToQuestionNumber: (Int) -> Unit,
    onClearJump: () -> Unit,
    onSpeakText: (String) -> Unit,
    onPracticeCategory: (BilsemCategory, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var jumpInput by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.study_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${studyState.totalMatchingCount} çözümlü soru bulundu · Sayfa ${studyState.pageIndex + 1} / ${studyState.totalPages}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Category Filter Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = studyState.selectedCategory == null,
                        onClick = {
                            onUpdateFilters(null, studyState.selectedDifficulty, studyState.pastExamOnly, 0)
                        },
                        label = { Text("Tümü (120.000)") },
                        modifier = Modifier
                            .tvFocusHighlight(cornerRadius = 10.dp)
                            .testTag("study_filter_all")
                    )
                }
                items(BilsemCategory.entries) { cat ->
                    FilterChip(
                        selected = studyState.selectedCategory == cat,
                        onClick = {
                            onUpdateFilters(cat, studyState.selectedDifficulty, studyState.pastExamOnly, 0)
                        },
                        label = { Text(cat.titleTr) },
                        modifier = Modifier
                            .tvFocusHighlight(cornerRadius = 10.dp)
                            .testTag("study_filter_${cat.id}")
                    )
                }
            }

            // Difficulty & Past-Year Filter Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = studyState.selectedDifficulty == null && !studyState.pastExamOnly,
                        onClick = { onUpdateFilters(studyState.selectedCategory, null, false, 0) },
                        label = { Text("Her Zorluk") },
                        modifier = Modifier.tvFocusHighlight(cornerRadius = 10.dp)
                    )
                }
                items(DifficultyLevel.entries) { diff ->
                    FilterChip(
                        selected = studyState.selectedDifficulty == diff,
                        onClick = {
                            val nextDiff = if (studyState.selectedDifficulty == diff) null else diff
                            onUpdateFilters(studyState.selectedCategory, nextDiff, studyState.pastExamOnly, 0)
                        },
                        label = { Text(diff.labelTr) },
                        modifier = Modifier
                            .tvFocusHighlight(cornerRadius = 10.dp)
                            .testTag("study_diff_${diff.name}")
                    )
                }
                item {
                    FilterChip(
                        selected = studyState.pastExamOnly,
                        onClick = {
                            onUpdateFilters(
                                studyState.selectedCategory,
                                studyState.selectedDifficulty,
                                !studyState.pastExamOnly,
                                0
                            )
                        },
                        label = { Text("Geçmiş Yıl Tarzı (15.000)") },
                        modifier = Modifier
                            .tvFocusHighlight(cornerRadius = 10.dp)
                            .testTag("study_past_exam_chip")
                    )
                }
            }

            // Jump to Question Number / Random Question Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = jumpInput,
                    onValueChange = { txt -> jumpInput = txt.filter { it.isDigit() }.take(6) },
                    label = { Text("Soru No (1–120000)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val num = jumpInput.toIntOrNull()
                        if (num != null) onJumpToQuestionNumber(num)
                    },
                    modifier = Modifier
                        .height(50.dp)
                        .tvFocusHighlight(cornerRadius = 12.dp)
                        .testTag("study_jump_button")
                ) {
                    Text("Git")
                }
                OutlinedButton(
                    onClick = {
                        val rnd = Random.nextInt(1, PuzzleGenerator.TOTAL_QUESTION_BANK_SIZE + 1)
                        jumpInput = rnd.toString()
                        onJumpToQuestionNumber(rnd)
                    },
                    modifier = Modifier
                        .height(50.dp)
                        .tvFocusHighlight(cornerRadius = 12.dp)
                        .testTag("study_random_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Casino, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rastgele")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (studyState.jumpedQuestion != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AmberContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Seçilen Soru: #${studyState.jumpedQuestion.questionNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnAmberContainer
                                )
                                OutlinedButton(
                                    onClick = onClearJump,
                                    modifier = Modifier.tvFocusHighlight(cornerRadius = 12.dp)
                                ) {
                                    Text("Listeye Dön")
                                }
                            }
                        }
                    }
                    item {
                        SolvedQuestionCard(
                            number = studyState.jumpedQuestion.questionNumber,
                            question = studyState.jumpedQuestion,
                            pickedOptionIndex = studyState.jumpedQuestion.correctOptionIndex,
                            onSpeakText = onSpeakText
                        )
                    }
                } else {
                    if (studyState.selectedCategory != null) {
                        val activeCat = studyState.selectedCategory
                        val activeLvl = studyState.selectedDifficulty?.levelInt ?: 1
                        item {
                            Button(
                                onClick = { onPracticeCategory(activeCat, activeLvl) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .tvFocusHighlight(cornerRadius = 14.dp)
                                    .testTag("study_practice_category_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${activeCat.titleTr} Testini Başlat",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    itemsIndexed(studyState.items) { _, q ->
                        SolvedQuestionCard(
                            number = q.questionNumber,
                            question = q,
                            pickedOptionIndex = q.correctOptionIndex,
                            onSpeakText = onSpeakText
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                enabled = studyState.pageIndex > 0,
                                onClick = {
                                    onUpdateFilters(
                                        studyState.selectedCategory,
                                        studyState.selectedDifficulty,
                                        studyState.pastExamOnly,
                                        studyState.pageIndex - 1
                                    )
                                },
                                modifier = Modifier
                                    .tvFocusHighlight(cornerRadius = 12.dp)
                                    .testTag("study_prev_page")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Önceki 20")
                            }

                            Text(
                                text = "${studyState.pageIndex + 1} / ${studyState.totalPages}",
                                style = MaterialTheme.typography.labelLarge
                            )

                            Button(
                                enabled = studyState.pageIndex + 1 < studyState.totalPages,
                                onClick = {
                                    onUpdateFilters(
                                        studyState.selectedCategory,
                                        studyState.selectedDifficulty,
                                        studyState.pastExamOnly,
                                        studyState.pageIndex + 1
                                    )
                                },
                                modifier = Modifier
                                    .tvFocusHighlight(cornerRadius = 12.dp)
                                    .testTag("study_next_page")
                            ) {
                                Text("Sonraki 20")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
