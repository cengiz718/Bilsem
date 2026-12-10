package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryProgressEntity
import com.example.domain.BilsemCategory
import com.example.domain.DifficultyLevel
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCoralContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.OrangeWarm
import com.example.ui.theme.PlumViolet
import com.example.ui.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onSelectLevel: (String, Int) -> Unit,
    onSelectQuestionCount: (Int) -> Unit,
    onSelectMixedDifficulty: (DifficultyLevel?) -> Unit,
    onStartCategory: (BilsemCategory, Int) -> Unit,
    onStartMixedExam: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val rankTitle = when {
        uiState.userStats.totalStars >= 30 -> "BİLSEM Ustası"
        uiState.userStats.totalStars >= 10 -> "Zeka Yıldızı"
        else -> "Minik Kaşif"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeroGreetingHeader(
                    rankTitle = rankTitle,
                    totalStars = uiState.userStats.totalStars,
                    streak = uiState.userStats.currentStreak
                )
            }

            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wide = maxWidth >= 680.dp
                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MixedExamBannerCard(
                                questionCount = uiState.selectedQuestionCount,
                                selectedDiff = uiState.selectedMixedDifficulty,
                                bestMixedScore = uiState.userStats.bestMixedExamScore,
                                onSelectDifficulty = onSelectMixedDifficulty,
                                onStartMixedExam = { onStartMixedExam(false) },
                                modifier = Modifier.weight(1f)
                            )
                            PastExamBannerCard(
                                questionCount = uiState.selectedQuestionCount,
                                onStartPastExam = { onStartMixedExam(true) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            MixedExamBannerCard(
                                questionCount = uiState.selectedQuestionCount,
                                selectedDiff = uiState.selectedMixedDifficulty,
                                bestMixedScore = uiState.userStats.bestMixedExamScore,
                                onSelectDifficulty = onSelectMixedDifficulty,
                                onStartMixedExam = { onStartMixedExam(false) }
                            )
                            PastExamBannerCard(
                                questionCount = uiState.selectedQuestionCount,
                                onStartPastExam = { onStartMixedExam(true) }
                            )
                        }
                    }
                }
            }

            item {
                QuestionCountSelector(
                    selectedCount = uiState.selectedQuestionCount,
                    onSelectCount = onSelectQuestionCount
                )
            }

            item {
                Text(
                    text = "${stringResource(R.string.categories_heading)} (${BilsemCategory.entries.size} Alan · 120.000+ Soru)",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = when {
                        maxWidth >= 820.dp -> 4
                        maxWidth >= 560.dp -> 3
                        maxWidth >= 340.dp -> 2
                        else -> 1
                    }
                    val categories = BilsemCategory.entries
                    val rows = categories.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                rowItems.forEach { category ->
                                    val progress = uiState.categoryProgress[category.id]
                                    val selectedLevel = uiState.selectedLevelByCategory[category.id]
                                        ?: progress?.unlockedLevel
                                        ?: 1
                                    CategoryCard(
                                        category = category,
                                        progress = progress,
                                        selectedLevel = selectedLevel,
                                        onSelectLevel = { lvl -> onSelectLevel(category.id, lvl) },
                                        onPlayClick = { onStartCategory(category, selectedLevel) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun QuestionCountSelector(
    selectedCount: Int,
    onSelectCount: (Int) -> Unit
) {
    val counts = listOf(10, 20, 30, 50)
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.question_count_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                counts.forEach { count ->
                    val isSelected = selectedCount == count
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .tvFocusHighlight(cornerRadius = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectCount(count) }
                            .testTag("question_count_$count")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$count Soru",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroGreetingHeader(
    rankTitle: String,
    totalStars: Int,
    streak: Int
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_mascot_baykus),
                contentDescription = stringResource(R.string.cd_mascot_owl),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(2.dp, AmberSecondary, CircleShape)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = rankTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MintContainer
                    ) {
                        Text(
                            text = "120.000+ Soru · TV & Mobil",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnMintContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.home_greeting),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    StatPill(
                        icon = Icons.Rounded.Star,
                        value = "$totalStars ${stringResource(R.string.stars_label)}",
                        containerColor = AmberContainer,
                        contentColor = OnAmberContainer,
                        iconTint = AmberSecondary
                    )
                    StatPill(
                        icon = Icons.Rounded.Bolt,
                        value = "$streak ${stringResource(R.string.streak_label)}",
                        containerColor = CoralContainer,
                        contentColor = OnCoralContainer,
                        iconTint = CoralError
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    icon: ImageVector,
    value: String,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

@Composable
private fun MixedExamBannerCard(
    questionCount: Int,
    selectedDiff: DifficultyLevel?,
    bestMixedScore: Int,
    onSelectDifficulty: (DifficultyLevel?) -> Unit,
    onStartMixedExam: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(cornerRadius = 24.dp)
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(CobaltPrimary, PlumViolet)
                )
            )
            .clickable(onClick = onStartMixedExam)
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AmberSecondary,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.mixed_exam_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
            Text(
                text = "10 zeka alanından $questionCount çözümlü soru!",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val options: List<Pair<DifficultyLevel?, String>> = listOf(
                    null to "Karma",
                    DifficultyLevel.EASY to "Kolay",
                    DifficultyLevel.MEDIUM to "Orta",
                    DifficultyLevel.HARD to "Zor"
                )
                options.forEach { (diff, label) ->
                    val active = selectedDiff == diff
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) AmberSecondary else Color.White.copy(alpha = 0.18f),
                        modifier = Modifier
                            .tvFocusHighlight(cornerRadius = 10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDifficulty(diff) }
                            .testTag("mixed_diff_${diff?.name ?: "all"}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) OnAmberContainer else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bestMixedScore > 0) {
                    Text(
                        text = "En İyi: $bestMixedScore",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Button(
                    onClick = onStartMixedExam,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberSecondary,
                        contentColor = OnAmberContainer
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .tvFocusHighlight(cornerRadius = 50.dp, focusColor = Color.White)
                        .testTag("start_mixed_exam_button")
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(R.string.start_now), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun PastExamBannerCard(
    questionCount: Int,
    onStartPastExam: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(cornerRadius = 24.dp)
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(OrangeWarm, CoralError)
                )
            )
            .clickable(onClick = onStartPastExam)
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                    Icon(
                        imageVector = Icons.Rounded.HistoryEdu,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.past_exam_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
            Text(
                text = "2018–2025 BİLSEM 1. sınıf sınav kalıplarından $questionCount çözümlü soru.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.94f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onStartPastExam,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = OnCoralContainer
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .tvFocusHighlight(cornerRadius = 50.dp, focusColor = AmberSecondary)
                        .testTag("start_past_exam_button")
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Sınavı Başlat", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: BilsemCategory,
    progress: CategoryProgressEntity?,
    selectedLevel: Int,
    onSelectLevel: (Int) -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stars = progress?.starsEarned ?: 0
    val solved = progress?.questionsSolved ?: 0
    val icon = categoryIcon(category)
    val diffLabels = listOf("Kolay", "Orta", "Zor")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(cornerRadius = 20.dp)
            .testTag("category_card_${category.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onPlayClick
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = category.containerColor
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = category.accentColor,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(26.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = stringResource(R.string.cd_star_icon),
                        tint = AmberSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$stars",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = category.titleTr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = category.subtitleTr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (lvl in 1..3) {
                    val isSelected = selectedLevel == lvl
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) category.accentColor else category.containerColor.copy(alpha = 0.6f),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .tvFocusHighlight(cornerRadius = 10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectLevel(lvl) }
                            .testTag("level_pill_${category.id}_$lvl")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = diffLabels[lvl - 1],
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) Color.White else category.accentColor
                            )
                        }
                    }
                }
            }

            val masteryFraction = (solved.toFloat() / 40f).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { masteryFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = category.accentColor,
                trackColor = category.containerColor
            )
        }
    }
}

private fun categoryIcon(category: BilsemCategory): ImageVector = when (category) {
    BilsemCategory.PATTERN -> Icons.Rounded.Extension
    BilsemCategory.MATRIX -> Icons.Rounded.GridView
    BilsemCategory.ODD_ONE_OUT -> Icons.Rounded.Search
    BilsemCategory.SHADOW -> Icons.Rounded.Lightbulb
    BilsemCategory.SYMMETRY -> Icons.Rounded.Flip
    BilsemCategory.MEMORY -> Icons.Rounded.Psychology
    BilsemCategory.PART_WHOLE -> Icons.Rounded.DashboardCustomize
    BilsemCategory.CODING -> Icons.Rounded.QrCode2
    BilsemCategory.ROTATION -> Icons.Rounded.RotateRight
    BilsemCategory.CUBE_COUNTING -> Icons.Rounded.ViewInAr
}
