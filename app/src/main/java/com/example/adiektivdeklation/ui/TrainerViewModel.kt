package com.example.adiektivdeklation.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.adiektivdeklation.di.AppContainer
import com.example.adiektivdeklation.domain.generator.ExerciseGenerator
import com.example.adiektivdeklation.domain.model.AnswerMode
import com.example.adiektivdeklation.domain.model.AnswerResult
import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.DeclensionFilters
import com.example.adiektivdeklation.domain.model.Exercise
import com.example.adiektivdeklation.domain.model.ExerciseStat
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number
import com.example.adiektivdeklation.domain.usecase.Achievement
import com.example.adiektivdeklation.domain.usecase.AchievementEngine
import com.example.adiektivdeklation.domain.usecase.DailyProgress
import com.example.adiektivdeklation.domain.usecase.DeckUseCase
import com.example.adiektivdeklation.domain.usecase.StatsCalculator
import com.example.adiektivdeklation.domain.usecase.StatsSummary
import com.example.adiektivdeklation.domain.usecase.WeakSpotSelector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TrainerUiState(
    val filters: DeclensionFilters = DeclensionFilters(),
    val exercise: Exercise? = null,
    val result: AnswerResult? = null,
    val input: String = "",
    val stats: StatsSummary = StatsSummary(0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
    val isLoading: Boolean = true,
    val showEndingsTable: Boolean = false,
    val errorOnly: Boolean = false,
    val errorMessage: String? = null,
    val dailyGoal: Int = AppSettings.DEFAULT_DAILY_GOAL,
    val answeredToday: Int = 0,
    val achievements: List<Achievement> = emptyList()
)

class TrainerViewModel(
    private val repository: com.example.adiektivdeklation.domain.repository.DictionaryRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val statsCalculator = StatsCalculator()
    private val deck = DeckUseCase(generatorFactory = ::createGenerator)

    private val _uiState = MutableStateFlow(TrainerUiState())
    val uiState: StateFlow<TrainerUiState> = _uiState.asStateFlow()

    private val _dictionaryCounts = MutableStateFlow(Triple(0, 0, 0)) // nouns, adjectives, verbs
    val dictionaryCounts: StateFlow<Triple<Int, Int, Int>> = _dictionaryCounts.asStateFlow()

    private var nouns: List<com.example.adiektivdeklation.domain.model.Noun> = emptyList()
    private var adjectives: List<com.example.adiektivdeklation.domain.model.Adjective> = emptyList()
    private var noWeakForErrorMode = false

    init {
        val savedFilters = savedStateHandle.get<DeclensionFilters>(KEY_FILTERS)
        if (savedFilters != null) {
            _uiState.value = _uiState.value.copy(filters = savedFilters)
        }
        viewModelScope.launch {
            try {
                repository.ensureSeeded()
                reloadDictionary()
                refreshStats()
                val restored = savedStateHandle.get<Exercise>(KEY_EXERCISE)
                if (restored != null) {
                    deck.restore(restored, savedStateHandle.get<AnswerResult>(KEY_RESULT))
                    _uiState.value = _uiState.value.copy(
                        exercise = restored,
                        result = savedStateHandle.get(KEY_RESULT),
                        isLoading = false
                    )
                } else {
                    nextCard()
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Ошибка загрузки словаря: ${e.message}")
            }
        }
    }

    /** Called after user word import/deletion so new words enter the trainer immediately. */
    suspend fun reloadDictionary() {
        nouns = repository.getNouns()
        adjectives = repository.getAdjectives()
        _dictionaryCounts.value = Triple(nouns.size, adjectives.size, repository.getVerbs().size)
        if (_uiState.value.errorOnly) applyWeakScope()
        else refreshAdaptiveBoost()
    }

    private fun createGenerator(): ExerciseGenerator = ExerciseGenerator(nouns, adjectives)

    fun nextCard() {
        val state = _uiState.value
        if (!state.filters.hasPossibleCombination()) return
        if (state.errorOnly && noWeakForErrorMode) {
            _uiState.value = state.copy(
                exercise = null,
                result = null,
                input = "",
                isLoading = false,
                errorMessage = "Пока нет ошибок: ответьте на несколько карточек, и режим «Только ошибки» заработает."
            )
            return
        }
        val ex = deck.next(state.filters)
        savedStateHandle[KEY_EXERCISE] = ex
        savedStateHandle[KEY_RESULT] = null
        _uiState.value = _uiState.value.copy(
            exercise = ex,
            result = null,
            input = "",
            isLoading = false,
            errorMessage = if (state.errorOnly && ex == null) "Нет карточек для выбранных фильтров в режиме «Только ошибки»." else null
        )
    }

    fun setInput(value: String) {
        _uiState.value = _uiState.value.copy(input = value)
    }

    fun submitAnswer() {
        val state = _uiState.value
        if (state.exercise == null || state.result != null) return
        val result = deck.check(state.input)
        savedStateHandle[KEY_RESULT] = result
        _uiState.value = _uiState.value.copy(result = result)
        val ex = state.exercise
        viewModelScope.launch {
            repository.recordStat(
                ExerciseStat(
                    timestamp = System.currentTimeMillis(),
                    case = ex.case,
                    gender = ex.gender,
                    number = ex.number,
                    articleType = ex.articleType,
                    adjectiveLemma = ex.adjectiveLemma,
                    nounLemma = ex.nounLemma,
                    prompt = ex.sentence,
                    correctAnswer = ex.correctAnswer,
                    userAnswer = result.userAnswer,
                    isCorrect = result.isCorrect,
                    isDontKnow = false
                )
            )
            refreshStats()
            if (_uiState.value.errorOnly) applyWeakScope() else refreshAdaptiveBoost()
        }
    }

    fun dontKnow() {
        val state = _uiState.value
        val ex = state.exercise ?: return
        if (state.result != null) return
        val result = deck.dontKnow(state.filters)
        savedStateHandle[KEY_RESULT] = result
        _uiState.value = _uiState.value.copy(result = result)
        viewModelScope.launch {
            repository.recordStat(
                ExerciseStat(
                    timestamp = System.currentTimeMillis(),
                    case = ex.case,
                    gender = ex.gender,
                    number = ex.number,
                    articleType = ex.articleType,
                    adjectiveLemma = ex.adjectiveLemma,
                    nounLemma = ex.nounLemma,
                    prompt = ex.sentence,
                    correctAnswer = ex.correctAnswer,
                    userAnswer = null,
                    isCorrect = false,
                    isDontKnow = true
                )
            )
            refreshStats()
        }
    }

    fun toggleFilter(update: (DeclensionFilters) -> DeclensionFilters) {
        val current = _uiState.value.filters
        val next = update(current)
        if (!next.hasPossibleCombination()) return // never allow empty selection
        savedStateHandle[KEY_FILTERS] = next
        _uiState.value = _uiState.value.copy(filters = next)
        nextCard()
    }

    fun toggleCase(item: Case) = toggleFilter { f ->
        val set = if (item in f.cases) f.cases - item else f.cases + item
        f.copy(cases = if (set.isEmpty()) f.cases else set)
    }

    fun toggleArticleType(item: ArticleType) = toggleFilter { f ->
        val set = if (item in f.articleTypes) f.articleTypes - item else f.articleTypes + item
        f.copy(articleTypes = if (set.isEmpty()) f.articleTypes else set)
    }

    fun toggleNumber(item: Number) = toggleFilter { f ->
        val set = if (item in f.numbers) f.numbers - item else f.numbers + item
        f.copy(numbers = if (set.isEmpty()) f.numbers else set)
    }

    fun toggleGender(item: Gender) = toggleFilter { f ->
        val set = if (item in f.genders) f.genders - item else f.genders + item
        f.copy(genders = if (set.isEmpty()) f.genders else set)
    }

    fun toggleErrorOnly() {
        val enabled = !_uiState.value.errorOnly
        _uiState.value = _uiState.value.copy(errorOnly = enabled)
        viewModelScope.launch {
            if (enabled) applyWeakScope() else {
                noWeakForErrorMode = false
                deck.setScope()
                refreshAdaptiveBoost()
            }
            nextCard()
        }
    }

    private suspend fun applyWeakScope() {
        val weak = WeakSpotSelector.select(repository.getAllStats())
        noWeakForErrorMode = weak.isEmpty
        if (noWeakForErrorMode) {
            deck.setScope()
        } else {
            deck.setScope(weak.adjectiveLemmas, weak.nounLemmas, weak.cases)
        }
    }

    /** Priority user words and weak spots are preferred in normal mode. */
    private suspend fun refreshAdaptiveBoost() {
        if (_uiState.value.errorOnly) return
        val weak = WeakSpotSelector.select(repository.getAllStats())
        val priorityAdjectives = adjectives.filter { it.isPriority }.map { it.lemma.lowercase() }.toSet()
        val priorityNouns = nouns.filter { it.isPriority }.map { it.lemma.lowercase() }.toSet()
        deck.setBoost(priorityAdjectives + weak.adjectiveLemmas, priorityNouns + weak.nounLemmas)
    }

    fun toggleEndingsTable() {
        _uiState.value = _uiState.value.copy(showEndingsTable = !_uiState.value.showEndingsTable)
    }

    fun setAnswerMode(mode: AnswerMode) {
        toggleFilter { it.copy(answerMode = mode) }
    }

    suspend fun refreshStatsPublic() = refreshStats()

    private suspend fun refreshStats() {
        val allStats = repository.getAllStats()
        val recent = repository.getRecentStatsSnapshot(100)
        val goal = repository.getSetting(AppSettingsViewModel.KEY_DAILY_GOAL)?.toIntOrNull()
            ?.takeIf { it in AppSettings.DAILY_GOAL_OPTIONS } ?: AppSettings.DEFAULT_DAILY_GOAL
        val now = System.currentTimeMillis()
        _uiState.value = _uiState.value.copy(
            stats = statsCalculator.compute(allStats, recent),
            dailyGoal = goal,
            answeredToday = DailyProgress.answeredToday(allStats, now),
            achievements = AchievementEngine.evaluate(allStats, goal, now)
        )
    }

    companion object {
        private const val KEY_FILTERS = "filters"
        private const val KEY_EXERCISE = "exercise"
        private const val KEY_RESULT = "result"

        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = requireNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val container = (app as android.app.Application).let {
                    (it as? HasContainer)?.container ?: AppContainer.get(it).also { c -> (it as HasContainer).container = c }
                }
                return TrainerViewModel(container.repository, extras.createSavedStateHandle()) as T
            }
        }
    }
}

interface HasContainer {
    var container: AppContainer?
}
