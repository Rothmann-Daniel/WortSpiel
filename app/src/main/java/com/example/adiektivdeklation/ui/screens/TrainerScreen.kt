package com.example.adiektivdeklation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number
import com.example.adiektivdeklation.ui.TrainerUiState
import com.example.adiektivdeklation.ui.components.EndingsTableDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrainerScreen(
    state: TrainerUiState,
    onToggleCase: (Case) -> Unit,
    onToggleArticleType: (ArticleType) -> Unit,
    onToggleNumber: (Number) -> Unit,
    onToggleGender: (Gender) -> Unit,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDontKnow: () -> Unit,
    onNext: () -> Unit,
    onShowEndings: () -> Unit,
    onDismissEndings: () -> Unit,
    onOpenStats: () -> Unit,
    onAnswerModeChange: (com.example.adiektivdeklation.domain.model.AnswerMode) -> Unit,
    onOpenAbout: () -> Unit,
    onToggleErrorOnly: () -> Unit,
    onSpeak: (String) -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenWords: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopAppBar(
            title = { Text("Тренажёр прилагательных", maxLines = 1) }
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onOpenFlashcards) { Text("Карты") }
                TextButton(onClick = onOpenWords) { Text("Слова") }
                TextButton(onClick = onOpenStats) { Text("Статистика") }
                TextButton(onClick = onOpenSettings) { Text("⚙ Настройки") }
                TextButton(onClick = onShowEndings) { Text("? Окончания") }
                TextButton(onClick = onOpenAbout) { Text("О программе") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.filters.answerMode == com.example.adiektivdeklation.domain.model.AnswerMode.INPUT,
                    onClick = { onAnswerModeChange(com.example.adiektivdeklation.domain.model.AnswerMode.INPUT) },
                    label = { Text("Свободный ввод") }
                )
                FilterChip(
                    selected = state.filters.answerMode == com.example.adiektivdeklation.domain.model.AnswerMode.CHOICE,
                    onClick = { onAnswerModeChange(com.example.adiektivdeklation.domain.model.AnswerMode.CHOICE) },
                    label = { Text("Выбор варианта") }
                )
                FilterChip(
                    selected = state.errorOnly,
                    onClick = onToggleErrorOnly,
                    label = { Text("Только ошибки") }
                )
            }
            if (state.errorMessage != null) {
                Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Цель дня: ${state.answeredToday} / ${state.dailyGoal}" + if (state.answeredToday >= state.dailyGoal) " — выполнена! 🎉" else "",
                    style = MaterialTheme.typography.bodyMedium
                )
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { if (state.dailyGoal <= 0) 0f else (state.answeredToday.toFloat() / state.dailyGoal).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            FilterSection(state, onToggleCase, onToggleArticleType, onToggleNumber, onToggleGender)

            val ex = state.exercise
            if (state.isLoading) {
                Text("Загрузка словаря…", modifier = Modifier.padding(24.dp))
            } else if (ex == null) {
                Text("Нет подходящих карточек для выбранных фильтров.", modifier = Modifier.padding(24.dp))
            } else {
                val res = state.result
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            res == null -> MaterialTheme.colorScheme.surfaceVariant
                            res.isDontKnow -> MaterialTheme.colorScheme.tertiaryContainer
                            res.isCorrect -> Color(0xFF2E7D32).copy(alpha = 0.16f)
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                    )
                ) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val numRu = if (ex.number == Number.SINGULAR) "ед. ч." else "мн. ч."
                        val genderRu = if (ex.number == Number.SINGULAR) when (ex.gender) {
                            Gender.MASCULINE -> ", мужской род"
                            Gender.FEMININE -> ", женский род"
                            Gender.NEUTER -> ", средний род"
                        } else ""
                        val context = "${ex.case.labelDe}, $numRu$genderRu, ${ex.article.labelRu}"
                        Text(context, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Text(ex.sentence, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { onSpeak(ex.sentence.replace("___", ex.correctAnswer)) },
                            modifier = Modifier.semantics { contentDescription = "Прослушать предложение по-немецки" }
                        ) { Text("🔊 Озвучить") }
                        Spacer(Modifier.height(12.dp))

                        if (res == null) {
                            if (state.filters.answerMode == com.example.adiektivdeklation.domain.model.AnswerMode.CHOICE) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ex.options.forEach { opt ->
                                        FilterChip(selected = state.input == opt, onClick = { onInputChange(opt) }, label = { Text(opt) })
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = onSubmit, modifier = Modifier.weight(1f), enabled = state.input.isNotBlank()) { Text("Проверить") }
                                    OutlinedButton(onClick = onDontKnow) { Text("Не знаю") }
                                }
                            } else {
                                OutlinedTextField(
                                    value = state.input,
                                    onValueChange = onInputChange,
                                    label = { Text("Форма прилагательного (например, hohe)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("ä", "ö", "ü", "ß").forEach { ch ->
                                        OutlinedButton(onClick = { onInputChange(state.input + ch) }) {
                                            Text(ch, style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = onSubmit, modifier = Modifier.weight(1f)) { Text("Проверить") }
                                    OutlinedButton(onClick = onDontKnow) { Text("Не знаю") }
                                }
                            }
                        } else {
                            val status = when {
                                res.isDontKnow -> "Ответ показан (не считается ошибкой)"
                                res.isCorrect -> "Верно!"
                                else -> "Неверно"
                            }
                            Text(status, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("Правильная форма: ${res.correctAnswer}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (res.umlautHint != null) {
                                Text(res.umlautHint!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Правило: ${res.ruleRu}", style = MaterialTheme.typography.bodyMedium)
                            Text("Перевод: ${res.translationRu}", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text("Следующая") }
                        }
                    }
                }
            }
        }
    }
    if (state.showEndingsTable) EndingsTableDialog(onDismiss = onDismissEndings)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(
    state: TrainerUiState,
    onToggleCase: (Case) -> Unit,
    onToggleArticleType: (ArticleType) -> Unit,
    onToggleNumber: (Number) -> Unit,
    onToggleGender: (Gender) -> Unit
) {
    val f = state.filters
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Падеж", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Case.entries.forEach { FilterChip(selected = it in f.cases, onClick = { onToggleCase(it) }, label = { Text(it.labelDe) }) }
        }
        Text("Тип артикля", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ArticleType.entries.forEach { FilterChip(selected = it in f.articleTypes, onClick = { onToggleArticleType(it) }, label = { Text(it.labelRu) }) }
        }
        Text("Число", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Number.entries.forEach { FilterChip(selected = it in f.numbers, onClick = { onToggleNumber(it) }, label = { Text(it.labelDe) }) }
        }
        if (Number.SINGULAR in f.numbers) {
            Text("Род (только в Singular)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Gender.entries.forEach { FilterChip(selected = it in f.genders, onClick = { onToggleGender(it) }, label = { Text(it.labelRu) }) }
            }
        }
    }
}
