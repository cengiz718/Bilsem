package com.example.ui.viewmodel

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BilsemDatabase
import com.example.data.CategoryProgressEntity
import com.example.data.ProgressRepository
import com.example.data.UserStatsEntity
import com.example.domain.BilsemCategory
import com.example.domain.BilsemQuestion
import com.example.domain.DifficultyLevel
import com.example.domain.PuzzleGenerator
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
    val selectedMixedDifficulty: DifficultyLevel? = null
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
    val isMixedExam: Boolean = false,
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
    val isFinished: Boolean = false,
    val starsEarnedThisRound: Int = 0,
    val newlyUnlockedBadges: List<String> = emptyList()
) {
    val currentQuestion: BilsemQuestion?
        get() = questions.getOrNull(currentIndex)
}

class BilsemViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ProgressRepository = ProgressRepository(
        BilsemDatabase.getInstance(application).progressDao()
    )

    private val selectedLevels = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val selectedCount = MutableStateFlow(20)
    private val selectedMixedDiff = MutableStateFlow<DifficultyLevel?>(null)

    val homeUiState: StateFlow<HomeUiState> = combine(
        repository.userStats,
        repository.categoryProgressMap,
        repository.earnedBadgeIds,
        selectedLevels,
        selectedCount,
        selectedMixedDiff
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        HomeUiState(
            userStats = values[0] as UserStatsEntity,
            categoryProgress = values[1] as Map<String, CategoryProgressEntity>,
            earnedBadgeIds = values[2] as Set<String>,
            selectedLevelByCategory = values[3] as Map<String, Int>,
            selectedQuestionCount = values[4] as Int,
            selectedMixedDifficulty = values[5] as DifficultyLevel?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    private val _studyState = MutableStateFlow(buildStudyState(null, null, false, 0, null))
    val studyState: StateFlow<StudyBankUiState> = _studyState.asStateFlow()

    private val _gameState = MutableStateFlow(GameSessionState())
    val gameState: StateFlow<GameSessionState> = _gameState.asStateFlow()

    private var memoryTimerJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false

    init {
        tts = TextToSpeech(application) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("tr", "TR"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA &&
                    res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    private fun buildStudyState(
        cat: BilsemCategory?,
        diff: DifficultyLevel?,
        pastOnly: Boolean,
        page: Int,
        jumped: BilsemQuestion?
    ): StudyBankUiState {
        val (items, total) = PuzzleGenerator.getStudyBankPage(
            category = cat,
            difficulty = diff,
            pastExamOnly = pastOnly,
            pageIndex = page,
            pageSize = 20
        )
        return StudyBankUiState(
            selectedCategory = cat,
            selectedDifficulty = diff,
            pastExamOnly = pastOnly,
            pageIndex = page,
            items = items,
            totalMatchingCount = total,
            jumpedQuestion = jumped
        )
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

    fun clearJumpedStudyQuestion() {
        _studyState.update { it.copy(jumpedQuestion = null) }
    }

    fun selectCategoryLevel(categoryId: String, level: Int) {
        selectedLevels.update { it + (categoryId to level.coerceIn(1, 3)) }
    }

    fun selectQuestionCount(count: Int) {
        selectedCount.value = count.coerceIn(10, 50)
    }

    fun selectMixedDifficulty(diff: DifficultyLevel?) {
        selectedMixedDiff.value = diff
    }

    fun startCategoryGame(category: BilsemCategory, level: Int) {
        val count = selectedCount.value
        val questions = PuzzleGenerator.generateCategorySession(
            category = category,
            level = level,
            count = count
        )
        startSession(
            category = category,
            isMixedExam = false,
            isPastExamMode = false,
            mixedDifficultyFilter = null,
            level = level,
            questions = questions
        )
    }

    fun startMixedExam(pastExamOnly: Boolean = false) {
        val count = selectedCount.value
        val diffFilter = selectedMixedDiff.value
        val questions = PuzzleGenerator.generateMixedExam(
            difficultyFilter = diffFilter,
            pastExamOnly = pastExamOnly,
            count = count
        )
        startSession(
            category = null,
            isMixedExam = true,
            isPastExamMode = pastExamOnly,
            mixedDifficultyFilter = diffFilter,
            level = diffFilter?.levelInt ?: 1,
            questions = questions
        )
    }

    fun replayLastSession() {
        val current = _gameState.value
        if (current.isMixedExam) {
            val questions = PuzzleGenerator.generateMixedExam(
                difficultyFilter = current.mixedDifficultyFilter,
                pastExamOnly = current.isPastExamMode,
                count = current.questions.size.coerceAtLeast(10)
            )
            startSession(
                category = null,
                isMixedExam = true,
                isPastExamMode = current.isPastExamMode,
                mixedDifficultyFilter = current.mixedDifficultyFilter,
                level = current.level,
                questions = questions
            )
        } else if (current.category != null) {
            startCategoryGame(current.category, current.level)
        }
    }

    private fun startSession(
        category: BilsemCategory?,
        isMixedExam: Boolean,
        isPastExamMode: Boolean,
        mixedDifficultyFilter: DifficultyLevel?,
        level: Int,
        questions: List<BilsemQuestion>
    ) {
        memoryTimerJob?.cancel()
        val firstIsMemory = questions.firstOrNull()?.isMemoryPhaseQuestion == true
        _gameState.value = GameSessionState(
            category = category,
            isMixedExam = isMixedExam,
            isPastExamMode = isPastExamMode,
            mixedDifficultyFilter = mixedDifficultyFilter,
            level = level,
            questions = questions,
            currentIndex = 0,
            isMemoryStudyPhase = firstIsMemory,
            memoryCountdownProgress = 1f
        )
        if (firstIsMemory) {
            launchMemoryCountdown()
        }
    }

    private fun launchMemoryCountdown() {
        memoryTimerJob?.cancel()
        memoryTimerJob = viewModelScope.launch {
            val totalMs = 3400L
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < totalMs) {
                delay(stepMs)
                elapsed += stepMs
                val remaining = (1f - elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
                _gameState.update { it.copy(memoryCountdownProgress = remaining) }
            }
            _gameState.update {
                it.copy(isMemoryStudyPhase = false, memoryCountdownProgress = 0f)
            }
        }
    }

    fun skipMemoryStudyPhase() {
        memoryTimerJob?.cancel()
        _gameState.update { it.copy(isMemoryStudyPhase = false, memoryCountdownProgress = 0f) }
    }

    fun selectAnswer(optionIndex: Int) {
        val state = _gameState.value
        if (state.isAnswerRevealed || state.isMemoryStudyPhase) return
        val question = state.currentQuestion ?: return
        val isCorrect = optionIndex == question.correctOptionIndex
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

    fun revealSolutionForCurrentQuestion() {
        val state = _gameState.value
        if (state.isAnswerRevealed || state.isMemoryStudyPhase) return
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
            }
        } else {
            finishSession(onFinished)
        }
    }

    private fun finishSession(onFinished: () -> Unit) {
        memoryTimerJob?.cancel()
        val state = _gameState.value
        val total = state.questions.size.coerceAtLeast(1)
        val ratio = state.correctCount.toFloat() / total
        val stars = when {
            ratio >= 0.8f -> 3
            ratio >= 0.5f -> 2
            state.correctCount >= 1 -> 1
            else -> 0
        }

        viewModelScope.launch {
            val unlocked = repository.recordSessionResult(
                categoryId = state.category?.id,
                isMixedExam = state.isMixedExam,
                totalQuestions = total,
                correctCount = state.correctCount,
                starsEarnedThisRound = stars,
                levelPlayed = state.level
            )
            _gameState.update {
                it.copy(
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
        tts?.stop()
        tts?.shutdown()
    }
}
