package com.example.adiektivdeklation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.adiektivdeklation.di.AppContainer
import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Verb
import com.example.adiektivdeklation.domain.repository.DictionaryRepository
import com.example.adiektivdeklation.domain.usecase.ImportFormat
import com.example.adiektivdeklation.domain.usecase.WordImportExport
import com.example.adiektivdeklation.domain.usecase.WordImportResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class WordTab { NOUNS, ADJECTIVES, VERBS }

data class WordsUiState(
    val tab: WordTab = WordTab.NOUNS,
    val query: String = "",
    val nouns: List<Noun> = emptyList(),
    val adjectives: List<Adjective> = emptyList(),
    val verbs: List<Verb> = emptyList(),
    val importPreview: WordImportResult? = null,
    val message: String? = null,
    val isLoading: Boolean = true
) {
    val userNounCount: Int get() = nouns.count { it.isUserCreated }
    val userAdjectiveCount: Int get() = adjectives.count { it.isUserCreated }
    val userVerbCount: Int get() = verbs.count { it.isUserCreated }
}

class WordsViewModel(
    private val repository: DictionaryRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(WordsUiState())
    val uiState: StateFlow<WordsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { reload() }
    }

    suspend fun reload() {
        repository.ensureSeeded()
        _uiState.value = _uiState.value.copy(
            nouns = repository.getNouns(),
            adjectives = repository.getAdjectives(),
            verbs = repository.getVerbs(),
            isLoading = false
        )
    }

    fun setTab(tab: WordTab) { _uiState.value = _uiState.value.copy(tab = tab) }
    fun setQuery(query: String) { _uiState.value = _uiState.value.copy(query = query) }
    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null) }

    suspend fun addNoun(item: Noun) {
        val key = "noun|${item.lemma.trim().lowercase()}|${item.gender.name}"
        if (key in repository.existingWordKeys()) {
            _uiState.value = _uiState.value.copy(message = "Такое существительное уже есть: ${item.lemma}")
            return
        }
        repository.insertUserNoun(item.copy(lemma = item.lemma.trim(), translationRu = item.translationRu.trim()))
        _uiState.value = _uiState.value.copy(message = "Добавлено: ${item.lemma}")
        reload()
    }

    suspend fun addAdjective(item: Adjective) {
        val key = "adjective|${item.lemma.trim().lowercase()}"
        if (key in repository.existingWordKeys()) {
            _uiState.value = _uiState.value.copy(message = "Такое прилагательное уже есть: ${item.lemma}")
            return
        }
        repository.insertUserAdjective(item.copy(lemma = item.lemma.trim(), translationRu = item.translationRu.trim(), baseForm = item.baseForm.ifBlank { item.lemma.trim() }))
        _uiState.value = _uiState.value.copy(message = "Добавлено: ${item.lemma}")
        reload()
    }

    suspend fun addVerb(item: Verb) {
        if (item.praesens3.isNullOrBlank() || item.perfekt.isBlank() || item.praeteritum.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "Для глагола нужны все 3 формы")
            return
        }
        repository.insertUserVerb(item.copy(infinitive = item.infinitive.trim(), translationRu = item.translationRu.trim()))
        _uiState.value = _uiState.value.copy(message = "Добавлено: ${item.infinitive}")
        reload()
    }

    suspend fun updateNoun(item: Noun) {
        val key = "noun|${item.lemma.trim().lowercase()}|${item.gender.name}"
        val current = repository.getNouns().firstOrNull { it.id == item.id }
        val currentKey = current?.let { "noun|${it.lemma.lowercase()}|${it.gender.name}" }
        if (key != currentKey && key in repository.existingWordKeys()) {
            _uiState.value = _uiState.value.copy(message = "Такое существительное уже есть: ${item.lemma}")
            return
        }
        repository.updateNoun(
            item.copy(
                lemma = item.lemma.trim(), translationRu = item.translationRu.trim(),
                isPriority = current?.isPriority ?: item.isPriority,
                isUserCreated = current?.isUserCreated ?: item.isUserCreated
            )
        )
        _uiState.value = _uiState.value.copy(message = "Сохранено: ${item.lemma}")
        reload()
    }

    suspend fun updateAdjective(item: Adjective) {
        val key = "adjective|${item.lemma.trim().lowercase()}"
        val current = repository.getAdjectives().firstOrNull { it.id == item.id }
        val currentKey = current?.let { "adjective|${it.lemma.lowercase()}" }
        if (key != currentKey && key in repository.existingWordKeys()) {
            _uiState.value = _uiState.value.copy(message = "Такое прилагательное уже есть: ${item.lemma}")
            return
        }
        repository.updateAdjective(
            item.copy(
                lemma = item.lemma.trim(), translationRu = item.translationRu.trim(),
                baseForm = current?.baseForm ?: item.baseForm.ifBlank { item.lemma.trim() },
                irregularStem = current?.irregularStem ?: item.irregularStem,
                undeclinable = current?.undeclinable ?: item.undeclinable,
                isPriority = current?.isPriority ?: item.isPriority,
                isUserCreated = current?.isUserCreated ?: item.isUserCreated
            )
        )
        _uiState.value = _uiState.value.copy(message = "Сохранено: ${item.lemma}")
        reload()
    }

    suspend fun updateVerb(item: Verb) {
        if (item.praesens3.isNullOrBlank() || item.perfekt.isBlank() || item.praeteritum.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "Для глагола нужны все 3 формы")
            return
        }
        val key = "verb|${item.infinitive.trim().lowercase()}|${item.perfekt.trim().lowercase()}"
        val current = repository.getVerbs().firstOrNull { it.id == item.id }
        val currentKey = current?.let { "verb|${it.infinitive.lowercase()}|${it.perfekt.lowercase()}" }
        if (key != currentKey && key in repository.existingWordKeys()) {
            _uiState.value = _uiState.value.copy(message = "Такой глагол уже есть: ${item.infinitive}")
            return
        }
        repository.updateVerb(
            item.copy(
                infinitive = item.infinitive.trim(), translationRu = item.translationRu.trim(),
                separablePrefix = current?.separablePrefix ?: item.separablePrefix,
                reflexive = current?.reflexive ?: item.reflexive,
                government = current?.government ?: item.government,
                isPriority = current?.isPriority ?: item.isPriority,
                isUserCreated = current?.isUserCreated ?: item.isUserCreated
            )
        )
        _uiState.value = _uiState.value.copy(message = "Сохранено: ${item.infinitive}")
        reload()
    }

    suspend fun delete(kind: String, id: Long) {
        when (kind) {
            "noun" -> repository.deleteNoun(id)
            "adjective" -> repository.deleteAdjective(id)
            "verb" -> repository.deleteVerb(id)
        }
        _uiState.value = _uiState.value.copy(message = "Слово удалено")
        reload()
    }

    suspend fun setPriority(kind: String, id: Long, priority: Boolean) {
        repository.setPriority(kind, id, priority)
        reload()
    }

    fun previewImport(text: String, format: ImportFormat) = viewModelScope.launch {
        val result = runCatching {
            WordImportExport.parse(text, format, repository.existingWordKeys())
        }.getOrElse {
            WordImportResult(errors = listOf("Ошибка разбора файла: ${it.message}"))
        }
        _uiState.value = _uiState.value.copy(importPreview = result)
    }

    fun dismissImportPreview() { _uiState.value = _uiState.value.copy(importPreview = null) }

    suspend fun commitImport() {
        val preview = _uiState.value.importPreview ?: return
        preview.nouns.forEach { repository.insertUserNoun(it) }
        preview.adjectives.forEach { repository.insertUserAdjective(it) }
        preview.verbs.forEach { repository.insertUserVerb(it) }
        _uiState.value = _uiState.value.copy(
            importPreview = null,
            message = "Импортировано слов: ${preview.validCount}, ошибок: ${preview.errors.size}"
        )
        reload()
    }

    suspend fun exportJson(): String {
        val user = repository.getUserWords()
        return WordImportExport.toJson(user.first, user.second, user.third)
    }

    suspend fun exportCsv(): String {
        val user = repository.getUserWords()
        return WordImportExport.toCsv(user.first, user.second, user.third)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = requireNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val container = (app as android.app.Application).let {
                    (it as? HasContainer)?.container ?: AppContainer.get(it).also { c -> (it as HasContainer).container = c }
                }
                return WordsViewModel(container.repository) as T
            }
        }
    }
}
