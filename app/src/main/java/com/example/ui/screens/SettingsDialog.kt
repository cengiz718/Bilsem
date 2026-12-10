package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppSettingsState
import com.example.data.DisplayFitMode
import com.example.data.UpdateCheckResult
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCoralContainer
import com.example.ui.theme.OnMintContainer

import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.minimumInteractiveComponentSize
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsDialog(
    settings: AppSettingsState,
    updateResult: UpdateCheckResult,
    lastBackupMs: Long? = null,
    backupStatus: String? = null,
    errorLogs: String = "",
    onSelectFitMode: (DisplayFitMode) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetAutoUpdate: (Boolean) -> Unit,
    onSaveUpdateSourceAndCheck: (String) -> Unit,
    onTriggerAutoBackup: () -> Unit = {},
    onRestoreLatestAutoBackup: () -> Unit = {},
    onExportBackupFile: () -> Unit = {},
    onImportBackupFile: () -> Unit = {},
    onClearErrorLogs: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var sourceInput by remember(settings.updateSource) { mutableStateOf(settings.updateSource) }
    var showErrorLogs by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ayarlar & Güncelleme",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .tvFocusHighlight(cornerRadius = 20.dp)
                        .testTag("settings_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_back_button))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Auto Screen Fit
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AspectRatio, null, tint = CobaltPrimary)
                            Text("Otomatik Ekrana Sığdırma", style = MaterialTheme.typography.titleMedium)
                        }
                        DisplayFitMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(cornerRadius = 10.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectFitMode(mode) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("fit_mode_${mode.name}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.fitMode == mode,
                                    onClick = { onSelectFitMode(mode) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.labelTr, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        mode.descTr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Remote Control & Audio
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.SettingsRemote, null, tint = CobaltPrimary)
                            Text("Kumanda Kontrolü & Ses", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Soruyu Otomatik Seslendir", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "Her yeni soru açıldığında Türkçe sesle okur",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.autoSpeakQuestion,
                                onCheckedChange = onSetAutoSpeak,
                                modifier = Modifier
                                    .tvFocusHighlight(cornerRadius = 16.dp)
                                    .testTag("settings_auto_speak_switch")
                            )
                        }
                        Text(
                            text = "Mi Box Kumanda Kısayolları:\n" +
                                "• Yön Tuşları + OK: Seçenekleri ve butonları yönetir\n" +
                                "• 1 / 2 / 3 / 4 Tuşları: Doğrudan A, B, C, D şıkkını seçer\n" +
                                "• Oynat/Duraklat (veya S): Soruyu veya çözümü seslendirir\n" +
                                "• Menü / Bilgi (veya H): İpucu gösterir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 3. Auto Update Section
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = CobaltContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, null, tint = CobaltPrimary)
                            Text("Otomatik Program Güncelleme", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Açılışta Güncelleme Kontrol Et", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "Mevcut sürüm: v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.autoCheckUpdates,
                                onCheckedChange = onSetAutoUpdate,
                                modifier = Modifier
                                    .tvFocusHighlight(cornerRadius = 16.dp)
                                    .testTag("settings_auto_update_switch")
                            )
                        }
                        OutlinedTextField(
                            value = sourceInput,
                            onValueChange = { sourceInput = it },
                            label = { Text("GitHub Repo veya JSON Güncelleme Adresi") },
                            placeholder = { Text("ör. kullanici/bilsem-zeka") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_update_source_input")
                        )
                        Button(
                            onClick = { onSaveUpdateSourceAndCheck(sourceInput) },
                            enabled = updateResult !is UpdateCheckResult.Checking,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(cornerRadius = 12.dp)
                                .testTag("settings_check_update_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (updateResult is UpdateCheckResult.Checking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Kontrol Ediliyor...")
                            } else {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Güncellemeyi Kontrol Et")
                            }
                        }

                        when (updateResult) {
                            is UpdateCheckResult.NoSourceConfigured -> {
                                Text(
                                    text = "Otomatik kontrol için yukarıya GitHub deponuzu (ör. kullanici/bilsem-zeka) veya sürüm JSON bağlantınızı girin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is UpdateCheckResult.UpToDate -> {
                                Surface(shape = RoundedCornerShape(10.dp), color = MintContainer) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = MintTertiary, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Programınız güncel! (v${updateResult.currentVersion})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OnMintContainer
                                        )
                                    }
                                }
                            }
                            is UpdateCheckResult.UpdateAvailable -> {
                                Surface(shape = RoundedCornerShape(10.dp), color = AmberContainer) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Yeni Sürüm Mevcut: ${updateResult.latestVersion}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = OnAmberContainer
                                        )
                                        if (updateResult.releaseNotes.isNotBlank()) {
                                            Text(
                                                text = updateResult.releaseNotes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = OnAmberContainer
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateResult.downloadUrl))
                                                context.startActivity(intent)
                                            },
                                            modifier = Modifier.tvFocusHighlight(cornerRadius = 10.dp)
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Yeni Sürümü İndir / Güncelle")
                                        }
                                    }
                                }
                            }
                            is UpdateCheckResult.Error -> {
                                Surface(shape = RoundedCornerShape(10.dp), color = CoralContainer) {
                                    Text(
                                        text = updateResult.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnCoralContainer,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                // 4. Backup & Student Data Protection
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MintContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MintTertiary.copy(alpha = 0.45f))
                ) {
                    val dateStr = lastBackupMs?.let {
                        SimpleDateFormat("dd MMM HH:mm", Locale("tr", "TR")).format(Date(it))
                    } ?: "Henüz yedek alınmadı"
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Backup, null, tint = MintTertiary)
                            Text("Otomatik Yedekleme & Veri Koruma", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Öğrenci puanları, rozetler ve oturum geçmişi güncellemelerde otomatik korunur. Son yedek: $dateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!backupStatus.isNullOrBlank()) {
                            Text(
                                text = backupStatus,
                                style = MaterialTheme.typography.labelMedium,
                                color = CobaltPrimary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTriggerAutoBackup,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(cornerRadius = 10.dp)
                                    .testTag("settings_auto_backup_button")
                            ) {
                                Icon(Icons.Rounded.Backup, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Yedek Al", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onRestoreLatestAutoBackup,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(cornerRadius = 10.dp)
                                    .testTag("settings_auto_restore_button")
                            ) {
                                Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Son Yedeği Yükle", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportBackupFile,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(cornerRadius = 10.dp)
                                    .testTag("settings_export_json_button")
                            ) {
                                Icon(Icons.Rounded.SaveAlt, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Dosyaya Kaydet", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onImportBackupFile,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(cornerRadius = 10.dp)
                                    .testTag("settings_import_json_button")
                            ) {
                                Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Dosyadan Yükle", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // 5. Crash & Error Logs
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                Icon(Icons.Rounded.BugReport, null, tint = CoralError)
                                Text("Hata Kayıtları", style = MaterialTheme.typography.titleSmall)
                            }
                            TextButton(
                                onClick = { showErrorLogs = !showErrorLogs },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (showErrorLogs) "Gizle" else "Göster")
                            }
                        }
                        if (showErrorLogs) {
                            Text(
                                text = errorLogs.ifBlank { "Kayıtlı hata bulunmuyor." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onClearErrorLogs,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hata Kayıtlarını Temizle")
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.app_producer),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .tvFocusHighlight(cornerRadius = 12.dp)
            ) {
                Text("Tamam")
            }
        }
    )
}
