package com.example.ui.viewmodel

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettingsState
import com.example.data.AppSettingsStore
import com.example.data.AppUpdateChecker
import com.example.data.BilsemDatabase
import com.example.data.CategoryProgressEntity
import com.example.data.CrashAndErrorLogger
import com.example.data.DisplayFitMode
import com.example.data.ProgressRepository
import com.example.data.StudentBackupManager
import com.example.data.UpdateCheckResult
import com.example.data.UserStatsEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.BilsemCategory
import com.example.domain.BilsemExamStage
import com.example.domain.BilsemQuestion
import com.example.domain.CategoryInsight
import com.example.domain.DifficultyLevel
import com.example.domain.ExamSimulationMode
import com.example.domain.ParentWeeklyReport
import com.example.domain.PuzzleGenerator
import com.example.domain.StudentLevelInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class HomeUiState(
    val userStats: UserStatsEntity = UserStatsEntity(),
    val categoryProgress: Map<String, CategoryProgressEntity> = emptyMap(),
    val earnedBadgeIds: Set<String> = emptySet(),
    val selectedLevelByCategory: Map<String, Int> = emptyMap(),
    val selectedQuestionCount: Int = 20,
    val selectedMixedDifficulty: DifficultyLevel? = null,
    val selectedExamStage: BilsemExamStage = BilsemExamStage.ALL_AREAS,
    val selectedSimulationMode: ExamSimulationMode = ExamSimulationMode.UNTIMED_LEARNING,
    val studentLevel: StudentLevelInfo = AnalyticsEngine.computeStudentLevel(0),
    val weakestArea: CategoryInsight? = null
)

data class StudyBankUiState(
    val selectedCategory: BilsemCategory? = null,
    val selectedDifficulty: DifficultyLevel? = null,
    val pastExamOnly: Boolean = false,
    val pageIndex: Int = 0,
    val pageSize: Int = 20,
    val items: List<BilsemQuestion> = emptyList(),
    val totalMatchingCount: Int = PuzzleGenerator.TOTAL_QUESTION_BANK_SIZE,
    val jumpedQuestion: BilsemQuestion? = null
) {
    val totalPages: Int
        get() = ((totalMatchingCount + pageSize - 1) / pageSize).coerceAtLeast(1)
}

data class GameSessionState(
    val category: BilsemCategory? = null,
    val examStage: BilsemExamStage = BilsemExamStage.ALL_AREAS,
    val isMixedExam: Boolean = false,
    val isTimedMode: Boolean = false,
    val isRealExamSimulation: Boolean = false,
    val isPastExamMode: Boolean = false,
    val mixedDifficultyFilter: DifficultyLevel? = null,
    val level: Int = 1,
    val questions: List<BilsemQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswerRevealed: Boolean = false,
    val isCorrectSelection: Boolean = false,
    val showHint: Boolean = false,
    val correctCount: Int = 0,
    val userAnswersByIndex: Map<Int, Int?> = emptyMap(),
    val isMemoryStudyPhase: Boolean = false,
    val memoryCountdownProgress: Float = 1f,
    val remainingSeconds: Int = 0,
    val totalTimerSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val isTimerPaused: Boolean = false,
    val timedOut: Boolean = false,
    val isFinished: Boolean = false,
    val starsEarnedThisRound: Int = 0,
    val newlyUnlockedBadges: List<String> = emptyList()
) {
    val currentQuestion: BilsemQuestion?
        get() = questions.getOrNull(currentIndex)
}

class BilsemViewModel(application: Application) : AndroidViewModel(application) {

    private val database: BilsemDatabase = BilsemDatabase.getInstance(application)
    private val repository: ProgressRepository = ProgressRepository(database.progressDao())
    private val settingsStore = AppSettingsStore(application)

    private val selectedLevels = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val selectedCount = MutableStateFlow(20)
    private val selectedMixedDiff = MutableStateFlow<DifficultyLevel?>(null)
    private val selectedStage = MutableStateFlow(BilsemExamStage.ALL_AREAS)
    private val selectedSimMode = MutableStateFlow(ExamSimulationMode.UNTIMED_LEARNING)

    val parentReport: StateFlow<ParentWeeklyReport> = combine(
        repository.categoryProgressMap,
        repository.recentSessions,
        repository.userStats
    ) { catMap, sessions, stats ->
        AnalyticsEngine.buildParentWeeklyReport(catMap, sessions, stats)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsEngine.buildParentWeeklyReport(emptyMap(), emptyList(), UserStatsEntity())
    )

    val homeUiState: StateFlow<HomeUiState> = combine(
        repository.userStats,
        repository.categoryProgressMap,
        repository.earnedBadgeIds,
        selectedLevels,
        selectedCount,
        selectedMixedDiff,
        selectedStage,
        selectedSimMode,
        parentReport
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        HomeUiState(
            userStats = values[0] as UserStatsEntity,
            categoryProgress = values[1] as Map<String, CategoryProgressEntity>,
            earnedBadgeIds = values[2] as Set<String>,
            selectedLevelByCategory = values[3] as Map<String, Int>,
            selectedQuestionCount = values[4] as Int,
            selectedMixedDifficulty = values[5] as DifficultyLevel?,
            selectedExamStage = values[6] as BilsemExamStage,
            selectedSimulationMode = values[7] as ExamSimulationMode,
            studentLevel = (values[8] as ParentWeeklyReport).studentLevel,
            weakestArea = (values[8] as ParentWeeklyReport).weakAreas.firstOrNull()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    val settingsState: StateFlow<AppSettingsState> = settingsStore.state

    private val _updateResult = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
    val updateResult: StateFlow<UpdateCheckResult> = _updateResult.asStateFlow()

    private val _lastBackupMs = MutableStateFlow<Long?>(StudentBackupManager.getLastAutoBackupTimestamp(application))
    val lastBackupMs: StateFlow<Long?> = _lastBackupMs.asStateFlow()

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    private val _errorLogs = MutableStateFlow(CrashAndErrorLogger.readLogs(application))
    val errorLogs: StateFlow<String> = _errorLogs.asStateFlow()

    private val _studyState = MutableStateFlow(buildStudyState(null, null, false, 0, null))
    val studyState: StateFlow<StudyBankUiState> = _studyState.asStateFlow()

    private val _gameState = MutableStateFlow(GameSessionState())
    val gameState: StateFlow<GameSessionState> = _gameState.asStateFlow()

    private var memoryTimerJob: Job? = null
    private var examTimerJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false

    init {
        CrashAndErrorLogger.install(application)
        tts = TextToSpeech(application) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("tr", "TR"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA &&
                    res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
        val initialSettings = settingsStore.state.value
        if (initialSettings.autoCheckUpdates && initialSettings.updateSource.isNotBlank()) {
            checkForUpdates(initialSettings.updateSource)
        }
    }

    fun setFitMode(mode: DisplayFitMode) = settingsStore.setFitMode(mode)
    fun setAutoSpeakQuestion(enabled: Boolean) = settingsStore.setAutoSpeakQuestion(enabled)
    fun setAutoCheckUpdates(enabled: Boolean) = settingsStore.setAutoCheckUpdates(enabled)

    fun saveUpdateSourceAndCheck(source: String) {
        settingsStore.setUpdateSource(source)
        checkForUpdates(source)
    }

    fun checkForUpdates(source: String = settingsStore.state.value.updateSource) {
        viewModelScope.launch {
            _updateResult.value = UpdateCheckResult.Checking
            val result = AppUpdateChecker.checkForUpdate(source)
            settingsStore.markCheckedNow()
            _updateResult.value = result
        }
    }

    suspend fun exportBackupJsonString(): String {
        StudentBackupManager.autoSaveSnapshot(getApplication(), database)
        _lastBackupMs.value = StudentBackupManager.getLastAutoBackupTimestamp(getApplication())
        return StudentBackupManager.buildBackupJson(database)
    }

    fun restoreFromBackupJson(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                StudentBackupManager.restoreFromJson(getApplication(), database, rawJson)
            }.onSuccess { summary ->
                _lastBackupMs.value = StudentBackupManager.getLastAutoBackupTimestamp(getApplication())
                _backupStatus.value = "Yedek geri yüklendi (${summary.restoredCategories} alan, ${summary.restoredBadges} rozet, ${summary.restoredSessions} oturum)."
            }.onFailure { err ->
                CrashAndErrorLogger.logError(getApplication(), "BackupRestore", "Yedek okunamadı", err)
                _errorLogs.value = CrashAndErrorLogger.readLogs(getApplication())
                _backupStatus.value = "Yedek dosyası geçersiz veya okunamadı."
            }
        }
    }

    fun triggerAutoBackupNow() {
        viewModelScope.launch {
            StudentBackupManager.autoSaveSnapshot(getApplication(), database)
            _lastBackupMs.value = StudentBackupManager.getLastAutoBackupTimestamp(getApplication())
            _backupStatus.value = "Öğrenci verileri otomatik yedeklendi."
        }
    }

    fun restoreLatestAutoBackup() {
        viewModelScope.launch {
            val summary = runCatching {
                StudentBackupManager.restoreLatestAutoBackup(getApplication(), database)
            }.onFailure { err ->
                CrashAndErrorLogger.logError(getApplication(), "AutoRestore", "Otomatik geri yükleme hatası", err)
            }.getOrNull()
            _backupStatus.value = if (summary != null) {
                "Son otomatik yedek geri yüklendi (${summary.restoredCategories} alan)."
            } else {
                "Henüz kaydedilmiş otomatik yedek bulunamadı."
            }
        }
    }

    fun clearErrorLogs() {
        CrashAndErrorLogger.clearLogs(getApplication())
        _errorLogs.value = CrashAndErrorLogger.readLogs(getApplication())
    }

    fun refreshDiagnostics() {
        _errorLogs.value = CrashAndErrorLogger.readLogs(getApplication())
        _lastBackupMs.value = StudentBackupManager.getLastAutoBackupTimestamp(getApplication())
    }

    private fun buildStudyState(
        cat: BilsemCategory?,
        diff: DifficultyLevel?,
        pastOnly: Boolean,
        page: Int,
        jumped: BilsemQuestion?
    ): StudyBankUiState {
        val (items, total) = PuzzleGenerator.getStudyBankPage(cat, diff, pastOnly, page, 20)
        return StudyBankUiState(cat, diff, pastOnly, page, 20, items, total, jumped)
    }

    fun updateStudyFilters(
        category: BilsemCategory? = _studyState.value.selectedCategory,
        difficulty: DifficultyLevel? = _studyState.value.selectedDifficulty,
        pastExamOnly: Boolean = _studyState.value.pastExamOnly,
        pageIndex: Int = 0
    ) {
        _studyState.value = buildStudyState(category, difficulty, pastExamOnly, pageIndex, null)
    }

    fun jumpToStudyQuestionNumber(questionNumberOneBased: Int) {
        val clamped = questionNumberOneBased.coerceIn(1, PuzzleGenerator.TOTAL_QUESTION_BANK_SIZE)
        val q = PuzzleGenerator.generateQuestionAt(clamped - 1).copy(isMemoryPhaseQuestion = false)
        _studyState.update { it.copy(jumpedQuestion = q) }
    }

    fun clearJumpedStudyQuestion() = _studyState.update { it.copy(jumpedQuestion = null) }
    fun selectCategoryLevel(categoryId: String, level: Int) =
        selectedLevels.update { it + (categoryId to level.coerceIn(1, 3)) }

    fun selectQuestionCount(count: Int) {
        selectedCount.value = count.coerceIn(10, 50)
    }

    fun selectMixedDifficulty(diff: DifficultyLevel?) {
        selectedMixedDiff.value = diff
    }

    fun selectExamStage(stage: BilsemExamStage) {
        selectedStage.value = stage
    }

    fun selectSimulationMode(mode: ExamSimulationMode) {
        selectedSimMode.value = mode
    }

    fun startCategoryGame(category: BilsemCategory, level: Int) {
        val count = selectedCount.value
        val questions = PuzzleGenerator.generateCategorySession(category, level, count)
        startSession(
            category = category,
            examStage = BilsemExamStage.ALL_AREAS,
            isMixedExam = false,
            isTimedMode = false,
            isRealExamSimulation = false,
            isPastExamMode = false,
            mixedDifficultyFilter = null,
            level = level,
            questions = questions
        )
    }

    fun startMixedExam(pastExamOnly: Boolean = false, forceMode: ExamSimulationMode? = null) {
        val count = selectedCount.value
        val diffFilter = selectedMixedDiff.value
        val stage = selectedStage.value
        val mode = forceMode ?: selectedSimMode.value
        val questions = PuzzleGenerator.generateExamByStage(stage, diffFilter, pastExamOnly, count)
        startSession(
            category = null,
            examStage = stage,
            isMixedExam = true,
            isTimedMode = mode != ExamSimulationMode.UNTIMED_LEARNING,
            isRealExamSimulation = mode == ExamSimulationMode.REAL_EXAM_SIMULATION,
            isPastExamMode = pastExamOnly,
            mixedDifficultyFilter = diffFilter,
            level = diffFilter?.levelInt ?: 1,
            questions = questions
        )
    }

    fun replayLastSession() {
        val cur = _gameState.value
        if (cur.isMixedExam) {
            val questions = PuzzleGenerator.generateExamByStage(
                stage = cur.examStage,
                difficultyFilter = cur.mixedDifficultyFilter,
                pastExamOnly = cur.isPastExamMode,
                count = cur.questions.size.coerceAtLeast(10)
            )
            startSession(
                category = null,
                examStage = cur.examStage,
                isMixedExam = true,
                isTimedMode = cur.isTimedMode,
                isRealExamSimulation = cur.isRealExamSimulation,
                isPastExamMode = cur.isPastExamMode,
                mixedDifficultyFilter = cur.mixedDifficultyFilter,
                level = cur.level,
                questions = questions
            )
        } else if (cur.category != null) {
            startCategoryGame(cur.category, cur.level)
        }
    }

    private fun startSession(
        category: BilsemCategory?,
        examStage: BilsemExamStage,
        isMixedExam: Boolean,
        isTimedMode: Boolean,
        isRealExamSimulation: Boolean,
        isPastExamMode: Boolean,
        mixedDifficultyFilter: DifficultyLevel?,
        level: Int,
        questions: List<BilsemQuestion>
    ) {
        memoryTimerJob?.cancel()
        examTimerJob?.cancel()
        val firstIsMemory = questions.firstOrNull()?.isMemoryPhaseQuestion == true
        val totalSecs = if (isTimedMode) (questions.size * 30).coerceAtLeast(120) else 0
        _gameState.value = GameSessionState(
            category = category,
            examStage = examStage,
            isMixedExam = isMixedExam,
            isTimedMode = isTimedMode,
            isRealExamSimulation = isRealExamSimulation,
            isPastExamMode = isPastExamMode,
            mixedDifficultyFilter = mixedDifficultyFilter,
            level = level,
            questions = questions,
            currentIndex = 0,
            isMemoryStudyPhase = firstIsMemory,
            memoryCountdownProgress = 1f,
            remainingSeconds = totalSecs,
            totalTimerSeconds = totalSecs
        )
        if (firstIsMemory) {
            launchMemoryCountdown()
        } else if (settingsStore.state.value.autoSpeakQuestion) {
            questions.firstOrNull()?.let { speakQuestion(it.questionText) }
        }
        launchSessionClock()
    }

    private fun launchSessionClock() {
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _gameState.value
                if (cur.isFinished) break
                if (cur.isTimerPaused || cur.isAnswerRevealed) continue

                val nextElapsed = cur.elapsedSeconds + 1
                if (cur.isTimedMode) {
                    val nextRem = (cur.remainingSeconds - 1).coerceAtLeast(0)
                    _gameState.update { it.copy(elapsedSeconds = nextElapsed, remainingSeconds = nextRem) }
                    if (nextRem <= 0) {
                        finishSession(timedOut = true, onFinished = {})
                        break
                    }
                } else {
                    _gameState.update { it.copy(elapsedSeconds = nextElapsed) }
                }
            }
        }
    }

    fun setTimerPaused(paused: Boolean) = _gameState.update { it.copy(isTimerPaused = paused) }

    private fun launchMemoryCountdown() {
        memoryTimerJob?.cancel()
        memoryTimerJob = viewModelScope.launch {
            val totalMs = 3400L
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < totalMs) {
                delay(stepMs)
                elapsed += stepMs
                _gameState.update { it.copy(memoryCountdownProgress = (1f - elapsed.toFloat() / totalMs).coerceIn(0f, 1f)) }
            }
            _gameState.update { it.copy(isMemoryStudyPhase = false, memoryCountdownProgress = 0f) }
        }
    }

    fun skipMemoryStudyPhase() {
        memoryTimerJob?.cancel()
        _gameState.update { it.copy(isMemoryStudyPhase = false, memoryCountdownProgress = 0f) }
    }

    fun selectAnswer(optionIndex: Int) {
        val state = _gameState.value
        if (state.isAnswerRevealed || state.isMemoryStudyPhase || state.isFinished) return
        if (state.isRealExamSimulation && state.selectedOptionIndex != null) return
        val question = state.currentQuestion ?: return
        val isCorrect = optionIndex == question.correctOptionIndex

        if (state.isRealExamSimulation) {
            _gameState.update {
                it.copy(
                    selectedOptionIndex = optionIndex,
                    correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                    userAnswersByIndex = it.userAnswersByIndex + (state.currentIndex to optionIndex)
                )
            }
            viewModelScope.launch {
                delay(300L)
                advanceOrFinish {}
            }
        } else {
            _gameState.update {
                it.copy(
                    selectedOptionIndex = optionIndex,
                    isAnswerRevealed = true,
                    isCorrectSelection = isCorrect,
                    correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                    userAnswersByIndex = it.userAnswersByIndex + (state.currentIndex to optionIndex)
                )
            }
        }
    }

    fun revealSolutionForCurrentQuestion() {
        val state = _gameState.value
        if (state.isAnswerRevealed || state.isMemoryStudyPhase || state.isFinished || state.isRealExamSimulation) return
        _gameState.update {
            it.copy(
                selectedOptionIndex = null,
                isAnswerRevealed = true,
                isCorrectSelection = false,
                userAnswersByIndex = it.userAnswersByIndex + (state.currentIndex to null)
            )
        }
    }

    fun toggleHint() {
        if (_gameState.value.isRealExamSimulation) return
        _gameState.update { it.copy(showHint = !it.showHint) }
    }

    fun advanceOrFinish(onFinished: () -> Unit) {
        val state = _gameState.value
        val nextIndex = state.currentIndex + 1
        if (nextIndex < state.questions.size) {
            val nextIsMemory = state.questions[nextIndex].isMemoryPhaseQuestion
            _gameState.update {
                it.copy(
                    currentIndex = nextIndex,
                    selectedOptionIndex = null,
                    isAnswerRevealed = false,
                    isCorrectSelection = false,
                    showHint = false,
                    isMemoryStudyPhase = nextIsMemory,
                    memoryCountdownProgress = 1f
                )
            }
            if (nextIsMemory) {
                launchMemoryCountdown()
            } else if (settingsStore.state.value.autoSpeakQuestion) {
                speakQuestion(state.questions[nextIndex].questionText)
            }
        } else {
            finishSession(timedOut = false, onFinished = onFinished)
        }
    }

    private fun finishSession(timedOut: Boolean, onFinished: () -> Unit) {
        memoryTimerJob?.cancel()
        examTimerJob?.cancel()
        val state = _gameState.value
        if (state.isFinished) return

        val total = state.questions.size.coerceAtLeast(1)
        val ratio = state.correctCount.toFloat() / total
        val stars = when {
            ratio >= 0.8f -> 3
            ratio >= 0.5f -> 2
            state.correctCount >= 1 -> 1
            else -> 0
        }

        val perCategory = mutableMapOf<String, Pair<Int, Int>>()
        state.questions.forEachIndexed { idx, q ->
            val catId = q.category.id
            val prev = perCategory[catId] ?: (0 to 0)
            val answeredCorrectly = state.userAnswersByIndex[idx] == q.correctOptionIndex
            perCategory[catId] = (prev.first + 1) to (prev.second + if (answeredCorrectly) 1 else 0)
        }

        viewModelScope.launch {
            val unlocked = runCatching {
                repository.recordSessionResult(
                    categoryId = state.category?.id,
                    isMixedExam = state.isMixedExam,
                    isTimedExam = state.isTimedMode,
                    isPastExamMode = state.isPastExamMode,
                    totalQuestions = total,
                    correctCount = state.correctCount,
                    starsEarnedThisRound = stars,
                    levelPlayed = state.level,
                    durationSeconds = state.elapsedSeconds,
                    perCategoryStats = perCategory
                )
            }.onFailure { err ->
                CrashAndErrorLogger.logError(getApplication(), "SaveSession", "Oturum kaydı hatası", err)
            }.getOrDefault(emptyList())

            StudentBackupManager.autoSaveSnapshot(getApplication(), database)
            _lastBackupMs.value = StudentBackupManager.getLastAutoBackupTimestamp(getApplication())

            _gameState.update {
                it.copy(
                    timedOut = timedOut,
                    isFinished = true,
                    starsEarnedThisRound = stars,
                    newlyUnlockedBadges = unlocked
                )
            }
            onFinished()
        }
    }

    fun speakQuestion(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bilsem_question")
        }
    }

    override fun onCleared() {
        super.onCleared()
        memoryTimerJob?.cancel()
        examTimerJob?.cancel()
        tts?.stop()
        tts?.shutdown()
    }
}
