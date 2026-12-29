package com.example.adiektivdeklation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.adiektivdeklation.domain.model.FlashcardMode
import com.example.adiektivdeklation.ui.FlashcardsUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FlashcardsScreen(
    state: FlashcardsUiState,
    onBack: () -> Unit,
    onModeChange: (FlashcardMode) -> Unit,
    onFlip: () -> Unit,
    onGrade: (Boolean) -> Unit,
    onResetProgress: () -> Unit
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopAppBar(
            title = { Text("Флеш-карты") },
            navigationIcon = { TextButton(onClick = onBack) { Text("← Назад") } },
            actions = { TextButton(onClick = onResetProgress) { Text("Сбросить") } }
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Интервалы Лейтнера: 1, 3, 7, 14, 30 дней", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlashcardMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { onModeChange(mode) },
                        label = { Text(mode.labelRu) }
                    )
                }
            }
            Text("Карточек готово: ${state.dueCount} из ${state.totalCards} · Разобрано за сеанс: ${state.reviewedInSession}")

            val card = state.card
            if (state.isLoading) {
                Text("Загрузка…")
            } else if (card == null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("На сегодня всё!", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text("Следующие карточки появятся по расписанию повторения. Можно переключить режим или сбросить прогресс.")
                    }
                }
            } else {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val box = card.progress?.box ?: 0
                        Text(if (box == 0) "Новая карточка" else "Коробка $box / 5", style = MaterialTheme.typography.labelLarge)
                        Text(card.front, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        if (state.flipped) {
                            Text(card.back, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            if (card.hint.isNotBlank()) {
                                Text(card.hint, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                            }
                        } else {
                            Text("Нажмите «Показать ответ»", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (!state.flipped) {
                    Button(
                        onClick = onFlip,
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Показать ответ на карточке" }
                    ) { Text("Показать ответ") }
                } else {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onGrade(true) },
                            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Помню, перейти в следующую коробку" }
                        ) { Text("Помню") }
                        OutlinedButton(
                            onClick = { onGrade(false) },
                            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Не помню, вернуть в коробку 1" }
                        ) { Text("Не помню") }
                    }
                }
            }
        }
    }
}
