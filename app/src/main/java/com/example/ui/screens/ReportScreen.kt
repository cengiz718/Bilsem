package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SessionHistoryEntity
import com.example.domain.AreaMasteryStatus
import com.example.domain.BilsemCategory
import com.example.domain.CategoryInsight
import com.example.domain.DailyActivityPoint
import com.example.domain.ParentWeeklyReport
import com.example.domain.StudentLevelInfo
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCoralContainer
import com.example.ui.theme.OnMintContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportScreen(
    report: ParentWeeklyReport,
    lastBackupMs: Long? = null,
    backupStatus: String? = null,
    onPracticeCategory: (BilsemCategory, Int) -> Unit,
    onStartTimedExam: () -> Unit,
    onExportBackup: (() -> Unit)? = null,
    onImportBackup: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.report_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Son 7 gün performansı, 10 zeka alanı ve zayıf alan önerileri",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Bilsem Zeka Haftalık Gelişim Raporu")
                                putExtra(Intent.EXTRA_TEXT, report.shareableSummaryTr)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Raporu Paylaş"))
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(cornerRadius = 14.dp)
                            .testTag("share_weekly_report_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.share_report), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                StudentLevelCard(levelInfo = report.studentLevel)
            }

            item {
                BilsemStageReadinessCard(
                    prePercent = report.preAssessmentReadinessPercent,
                    individualPercent = report.individualAssessmentReadinessPercent
                )
            }

            item {
                WeeklySummaryCard(
                    report = report,
                    onStartTimedExam = onStartTimedExam
                )
            }

            item {
                WeakAndStrongAreasCard(
                    report = report,
                    onPracticeCategory = onPracticeCategory
                )
            }

            if (report.recentSessions.isNotEmpty()) {
                item {
                    RecentSessionsCard(sessions = report.recentSessions.take(6))
                }
            }

            item {
                PedagogicalAndOfflineCard(
                    lastBackupMs = lastBackupMs,
                    backupStatus = backupStatus,
                    onExportBackup = onExportBackup,
                    onImportBackup = onImportBackup
                )
            }

            item {
                ProducerCreditCard()
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun StudentLevelCard(levelInfo: StudentLevelInfo) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = AmberContainer) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "S${levelInfo.level}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnAmberContainer
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Seviye ${levelInfo.level} · ${levelInfo.titleTr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Sonraki seviye için ${levelInfo.starsPerLevel - levelInfo.starsInCurrentLevel} yıldız kaldı",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = AmberContainer) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = AmberSecondary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${levelInfo.totalStars}",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnAmberContainer
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { levelInfo.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = AmberSecondary,
                trackColor = AmberContainer
            )
        }
    }
}

@Composable
private fun WeeklySummaryCard(
    report: ParentWeeklyReport,
    onStartTimedExam: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoGraph, null, tint = CobaltPrimary)
                    Text(
                        text = "Haftalık Çalışma Özeti (Son 7 Gün)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                val delta = report.accuracyDeltaPercent
                if (delta != null) {
                    val isPos = delta >= 0
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isPos) MintContainer else CoralContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPos) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = if (isPos) MintTertiary else CoralError,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${if (isPos) "+" else ""}%$delta",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPos) OnMintContainer else OnCoralContainer
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 540.dp
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        WeeklyMetricTile("Çözülen Soru", "${report.weeklyQuestionsSolved}", CobaltPrimary, Modifier.weight(1f))
                        WeeklyMetricTile("Başarı", "%${report.weeklyAccuracyPercent}", MintTertiary, Modifier.weight(1f))
                        WeeklyMetricTile("Süre", "${report.weeklyTotalMinutes} dk", AmberSecondary, Modifier.weight(1f))
                        WeeklyMetricTile("Süreli Deneme", "${report.weeklyTimedExamCount}", CoralError, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            WeeklyMetricTile("Çözülen Soru", "${report.weeklyQuestionsSolved}", CobaltPrimary, Modifier.weight(1f))
                            WeeklyMetricTile("Başarı", "%${report.weeklyAccuracyPercent}", MintTertiary, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            WeeklyMetricTile("Çalışma Süresi", "${report.weeklyTotalMinutes} dk", AmberSecondary, Modifier.weight(1f))
                            WeeklyMetricTile("Süreli Deneme", "${report.weeklyTimedExamCount}", CoralError, Modifier.weight(1f))
                        }
                    }
                }
            }

            WeeklyBarChart(daily = report.dailyActivity)

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = CobaltContainer.copy(alpha = 0.65f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Veli Değerlendirmesi ve Öneri",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = report.parentRecommendationTr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = onStartTimedExam,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(cornerRadius = 12.dp)
                            .testTag("report_start_timed_exam"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary)
                    ) {
                        Icon(Icons.Rounded.Timer, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gerçek Sınav Denemesi Başlat", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineSmall, color = accent)
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeeklyBarChart(daily: List<DailyActivityPoint>) {
    val maxVal = (daily.maxOfOrNull { it.solvedCount } ?: 0).coerceAtLeast(5)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Günlük Soru Aktivitesi",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val slotW = size.width / daily.size.coerceAtLeast(1)
            val barW = (slotW * 0.48f).coerceAtMost(36.dp.toPx())
            val chartH = size.height - 8.dp.toPx()

            daily.forEachIndexed { idx, point ->
                val left = idx * slotW + (slotW - barW) / 2f
                // Track bar
                drawRoundRect(
                    color = CobaltContainer.copy(alpha = 0.5f),
                    topLeft = Offset(left, 4.dp.toPx()),
                    size = Size(barW, chartH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                if (point.solvedCount > 0) {
                    val totalH = (point.solvedCount.toFloat() / maxVal) * chartH
                    val correctH = (point.correctCount.toFloat() / maxVal) * chartH
                    drawRoundRect(
                        color = CobaltPrimary.copy(alpha = 0.35f),
                        topLeft = Offset(left, chartH - totalH + 4.dp.toPx()),
                        size = Size(barW, totalH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = MintTertiary,
                        topLeft = Offset(left, chartH - correctH + 4.dp.toPx()),
                        size = Size(barW, correctH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            daily.forEach { point ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = point.dayLabelTr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${point.solvedCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CobaltPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun WeakAndStrongAreasCard(
    report: ParentWeeklyReport,
    onPracticeCategory: (BilsemCategory, Int) -> Unit
) {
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
            Text(
                text = stringResource(R.string.weak_areas_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "10 BİLSEM zeka alanındaki başarı analizi. Zayıf veya yeni alanlarda hemen çalışma başlatabilirsiniz.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            report.categoryInsights.forEach { insight ->
                InsightRow(
                    insight = insight,
                    onPractice = { onPracticeCategory(insight.category, insight.recommendedLevel) }
                )
            }
        }
    }
}

@Composable
private fun InsightRow(
    insight: CategoryInsight,
    onPractice: () -> Unit
) {
    val badgeBg = when (insight.status) {
        AreaMasteryStatus.WEAK -> CoralContainer
        AreaMasteryStatus.DEVELOPING -> AmberContainer
        AreaMasteryStatus.STRONG -> MintContainer
        AreaMasteryStatus.UNPLAYED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeText = when (insight.status) {
        AreaMasteryStatus.WEAK -> OnCoralContainer
        AreaMasteryStatus.DEVELOPING -> OnAmberContainer
        AreaMasteryStatus.STRONG -> OnMintContainer
        AreaMasteryStatus.UNPLAYED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val barColor = when (insight.status) {
        AreaMasteryStatus.WEAK -> CoralError
        AreaMasteryStatus.DEVELOPING -> AmberSecondary
        AreaMasteryStatus.STRONG -> MintTertiary
        AreaMasteryStatus.UNPLAYED -> MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${insight.category.intelligenceAreaTr} · ${insight.category.titleTr}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                        Text(
                            text = insight.status.labelTr,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { (insight.accuracyPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = if (insight.solved == 0) "Henüz soru çözülmedi"
                    else "${insight.correct}/${insight.solved} doğru (%${insight.accuracyPercent})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onPractice,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .tvFocusHighlight(cornerRadius = 12.dp)
                    .testTag("practice_insight_${insight.category.id}"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Çalış", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun RecentSessionsCard(sessions: List<SessionHistoryEntity>) {
    val formatter = SimpleDateFormat("dd MMM HH:mm", Locale("tr", "TR"))
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Son Çalışma Geçmişi",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            sessions.forEach { s ->
                val title = when {
                    s.isPastExamMode && s.isTimedExam -> "Süreli Geçmiş Yıllar Denemesi"
                    s.isPastExamMode -> "Geçmiş Yıllar Denemesi"
                    s.isMixedExam && s.isTimedExam -> "Süreli BİLSEM Denemesi"
                    s.isMixedExam -> "Karışık Deneme Sınavı"
                    else -> BilsemCategory.entries.firstOrNull { it.id == s.categoryId }?.titleTr ?: "BİLSEM Oyunu"
                }
                val mins = s.durationSeconds / 60
                val secs = s.durationSeconds % 60
                val durLabel = if (mins > 0) "${mins}d ${secs}s" else "${secs}s"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = "${formatter.format(Date(s.timestampMs))} · Süre: $durLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = MintContainer) {
                        Text(
                            text = "${s.correctCount}/${s.totalQuestions} doğru",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnMintContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BilsemStageReadinessCard(
    prePercent: Int,
    individualPercent: Int
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.School, null, tint = CobaltPrimary)
                Text(
                    text = "BİLSEM Süreçlerine Hazırlık Durumu",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StageReadinessTile(
                    title = "1. Aşama · Ön Değerlendirme",
                    subtitle = "Görsel algı, örüntü, matris, dikkat",
                    percent = prePercent,
                    accent = CobaltPrimary,
                    track = CobaltContainer,
                    modifier = Modifier.weight(1f)
                )
                StageReadinessTile(
                    title = "2. Aşama · Bireysel Değ.",
                    subtitle = "Hafıza, 3D küp, döndürme, mantık",
                    percent = individualPercent,
                    accent = MintTertiary,
                    track = MintContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StageReadinessTile(
    title: String,
    subtitle: String,
    percent: Int,
    accent: Color,
    track: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearProgressIndicator(
                    progress = { (percent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = track
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "%$percent",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun PedagogicalAndOfflineCard(
    lastBackupMs: Long?,
    backupStatus: String?,
    onExportBackup: (() -> Unit)?,
    onImportBackup: (() -> Unit)?
) {
    val formatter = SimpleDateFormat("dd MMM HH:mm", Locale("tr", "TR"))
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Backup, null, tint = MintTertiary)
                Text(
                    text = "Çevrimdışı Eğitim & Veri Güvencesi",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "• Tüm 120.000+ soru ve vektör görseller %100 özgün, telifsiz ve internet olmadan çevrimdışı çalışır.\n" +
                    "• 1. sınıf (6–7 yaş) seviyesine uygun adım adım çözüm mantığı öğretilir.\n" +
                    "• Güncelleme sırasında öğrenci ilerlemesi otomatik korunur.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (lastBackupMs != null) {
                Text(
                    text = "Son otomatik yedek: ${formatter.format(Date(lastBackupMs))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MintTertiary
                )
            }
            if (!backupStatus.isNullOrBlank()) {
                Text(
                    text = backupStatus,
                    style = MaterialTheme.typography.labelMedium,
                    color = CobaltPrimary
                )
            }
            if (onExportBackup != null && onImportBackup != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(cornerRadius = 12.dp)
                            .testTag("report_export_backup_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.SaveAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Yedek Dışa Aktar", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(cornerRadius = 12.dp)
                            .testTag("report_import_backup_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Yedekten Yükle", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ProducerCreditCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = CobaltPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.app_producer),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
