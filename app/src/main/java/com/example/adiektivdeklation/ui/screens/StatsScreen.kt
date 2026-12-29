package com.example.adiektivdeklation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.adiektivdeklation.domain.usecase.Achievement
import com.example.adiektivdeklation.domain.usecase.BreakdownRow
import com.example.adiektivdeklation.domain.usecase.StatsSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    stats: StatsSummary,
    onBack: () -> Unit,
    dailyGoal: Int = 20,
    answeredToday: Int = 0,
    achievements: List<Achievement> = emptyList()
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopAppBar(title = { Text("Статистика") }, navigationIcon = { TextButton(onClick = onBack) { Text("← Назад") } })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Цель дня", fontWeight = FontWeight.Bold)
                    Text("Сегодня отвечено: $answeredToday из $dailyGoal", style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        progress = { if (dailyGoal <= 0) 0f else (answeredToday.toFloat() / dailyGoal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (answeredToday >= dailyGoal && dailyGoal > 0) {
                        Text("Цель выполнена! 🎉", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Всего ответов: ${stats.totalAnswered}", fontWeight = FontWeight.Bold)
                    Text("Верно: ${stats.totalCorrect} · Неверно: ${stats.totalWrong}")
                    Text("Процент успеха: ${stats.successPercent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Текущая серия: ${stats.currentStreak} · Лучшая серия: ${stats.bestStreak}")
                }
            }
            if (achievements.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Достижения (${achievements.count { it.unlocked }} из ${achievements.size})", fontWeight = FontWeight.Bold)
                        achievements.forEach { a ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth()) {
                                    Text(
                                        (if (a.unlocked) "🏆 " else "🔒 ") + a.titleRu,
                                        modifier = Modifier.weight(1f),
                                        fontWeight = if (a.unlocked) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    Text(a.progressLabel, style = MaterialTheme.typography.labelMedium)
                                }
                                Text(a.descriptionRu, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LinearProgressIndicator(
                                    progress = { a.progressFraction },
                                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
            BreakdownCard("По падежам", stats.byCase)
            BreakdownCard("По родам", stats.byGender)
            BreakdownCard("По типам артикля", stats.byArticleType)
            BreakdownCard("По числу", stats.byNumber)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Последние карточки", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (stats.recent.isEmpty()) Text("Пока нет ответов")
                    else stats.recent.take(20).forEach { s ->
                        val mark = if (s.isDontKnow) "?" else if (s.isCorrect) "✓" else "✗"
                        Text("$mark ${s.prompt} → ${s.correctAnswer} (${s.userAnswer ?: "не знаю"})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownCard(title: String, rows: List<BreakdownRow>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            rows.forEach {
                Row(Modifier.fillMaxWidth()) {
                    Text(it.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("${it.correct}/${it.correct + it.wrong} (${it.percent}%)", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
