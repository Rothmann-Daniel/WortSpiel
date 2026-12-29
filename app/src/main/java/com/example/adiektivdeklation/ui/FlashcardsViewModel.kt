package com.example.adiektivdeklation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.adiektivdeklation.di.AppContainer
import com.example.adiektivdeklation.domain.model.Flashcard
import com.example.adiektivdeklation.domain.model.FlashcardMode
import com.example.adiektivdeklation.domain.model.FlashcardProgress
import com.example.adiektivdeklation.domain.repository.DictionaryRepository
import com.example.adiektivdeklation.domain.usecase.FlashcardDeckUseCase
import com.example.adiektivdeklation.domain.usecase.LeitnerScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FlashcardsUiState(
    val mode: FlashcardMode = FlashcardMode.NOUN_DE_RU,
    val card: Flashcard? = null,
    val flipped: Boolean = false,
    val dueCount: Int = 0,
    val totalCards: Int = 0,
    val reviewedInSession: Int = 0,
    val isLoading: Boolean = true
)

class FlashcardsViewModel(
    private val repository: DictionaryRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(FlashcardsUiState())
    val uiState: StateFlow<FlashcardsUiState> = _uiState.asStateFlow()

    private var nouns = emptyList<com.example.adiektivdeklation.domain.model.Noun>()
    private var adjectives = emptyList<com.example.adiektivdeklation.domain.model.Adjective>()
    private var verbs = emptyList<com.example.adiektivdeklation.domain.model.Verb>()
    private var progress = emptyMap<String, FlashcardProgress>()
    private var queue = emptyList<Flashcard>()
    private var index = 0

    init {
        viewModelScope.launch { load() }
    }

    suspend fun reload() = load()

    private suspend fun load() {
        repository.ensureSeeded()
        nouns = repository.getNouns()
        adjectives = repository.getAdjectives()
        verbs = repository.getVerbs()
        progress = repository.getFlashcardProgress()
        rebuildQueue(_uiState.value.mode)
    }

    private fun rebuildQueue(mode: FlashcardMode) {
        val deck = FlashcardDeckUseCase(nouns, adjectives, verbs, progress)
        queue = deck.dueCards(mode, limit = 20)
        index = 0
        val total = deck.buildCards(mode).size
        _uiState.value = _uiState.value.copy(
            mode = mode,
            card = queue.firstOrNull(),
            flipped = false,
            dueCount = queue.size,
            totalCards = total,
            isLoading = false
        )
    }

    fun setMode(mode: FlashcardMode) = rebuildQueue(mode)

    fun flip() {
        _uiState.value = _uiState.value.copy(flipped = !_uiState.value.flipped)
    }

    fun grade(remembered: Boolean) {
        val card = _uiState.value.card ?: return
        val current = progress[FlashcardDeckUseCase.progressKey(card.mode, card.wordId)]
        val next = LeitnerScheduler.next(current, remembered)
        progress = progress + (FlashcardDeckUseCase.progressKey(card.mode, card.wordId) to next)
        index++
        val nextCard = queue.getOrNull(index)
        _uiState.value = _uiState.value.copy(
            card = nextCard,
            flipped = false,
            dueCount = (queue.size - index).coerceAtLeast(0),
            reviewedInSession = _uiState.value.reviewedInSession + 1
        )
        viewModelScope.launch { repository.saveFlashcardProgress(next) }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.clearFlashcardProgress()
            _uiState.value = _uiState.value.copy(reviewedInSession = 0)
            load()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = requireNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val container = (app as android.app.Application).let {
                    (it as? HasContainer)?.container ?: AppContainer.get(it).also { c -> (it as HasContainer).container = c }
                }
                return FlashcardsViewModel(container.repository) as T
            }
        }
    }
}
