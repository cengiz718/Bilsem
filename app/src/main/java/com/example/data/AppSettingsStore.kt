package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DisplayFitMode(val labelTr: String, val descTr: String) {
    AUTO("Otomatik Sığdırma", "Telefon, tablet ve Mi Box TV ekranına göre otomatik boyutlanır"),
    TV_OVERSCAN("TV / Mi Box Modu", "Kumanda odağı ve TV kenar güvenliği ile tam sığdırma"),
    COMPACT("Kompakt Sığdırma", "Küçük ekranlarda tüm şıkları kaydırmasız tek bakışta gösterir")
}

data class AppSettingsState(
    val fitMode: DisplayFitMode = DisplayFitMode.AUTO,
    val autoSpeakQuestion: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val updateSource: String = "",
    val lastCheckedAtMs: Long = 0L
)

class AppSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("bilsem_settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    private fun load(): AppSettingsState {
        val fitName = prefs.getString("fit_mode", DisplayFitMode.AUTO.name)
        val fit = DisplayFitMode.entries.firstOrNull { it.name == fitName } ?: DisplayFitMode.AUTO
        return AppSettingsState(
            fitMode = fit,
            autoSpeakQuestion = prefs.getBoolean("auto_speak", false),
            autoCheckUpdates = prefs.getBoolean("auto_update", true),
            updateSource = prefs.getString("update_source", "") ?: "",
            lastCheckedAtMs = prefs.getLong("last_update_check", 0L)
        )
    }

    fun setFitMode(mode: DisplayFitMode) {
        prefs.edit().putString("fit_mode", mode.name).apply()
        _state.value = _state.value.copy(fitMode = mode)
    }

    fun setAutoSpeakQuestion(enabled: Boolean) {
        prefs.edit().putBoolean("auto_speak", enabled).apply()
        _state.value = _state.value.copy(autoSpeakQuestion = enabled)
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        prefs.edit().putBoolean("auto_update", enabled).apply()
        _state.value = _state.value.copy(autoCheckUpdates = enabled)
    }

    fun setUpdateSource(source: String) {
        val cleaned = source.trim()
        prefs.edit().putString("update_source", cleaned).apply()
        _state.value = _state.value.copy(updateSource = cleaned)
    }

    fun markCheckedNow() {
        val now = System.currentTimeMillis()
        prefs.edit().putLong("last_update_check", now).apply()
        _state.value = _state.value.copy(lastCheckedAtMs = now)
    }
}
