package com.example.adiektivdeklation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.adiektivdeklation.ui.AppSettings
import com.example.adiektivdeklation.ui.ThemeMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onTtsChange: (Boolean) -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onClearStats: () -> Unit,
    onResetFlashcards: () -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onReminderChange: (Boolean) -> Unit,
    onReminderHourChange: (Int) -> Unit
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopAppBar(title = { Text("Настройки") }, navigationIcon = { TextButton(onClick = onBack) { Text("← Назад") } })
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ежедневная цель", fontWeight = FontWeight.Bold)
                    Text("Ежедневная цель: ${settings.dailyGoal} карточек в день", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppSettings.DAILY_GOAL_OPTIONS.forEach { goal ->
                            FilterChip(selected = settings.dailyGoal == goal, onClick = { onDailyGoalChange(goal) }, label = { Text("$goal") })
                        }
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Напоминание", fontWeight = FontWeight.Bold)
                    SwitchRow("Ежедневное напоминание", settings.reminderEnabled, onReminderChange)
                    Text("Время напоминания", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppSettings.REMINDER_HOURS.forEach { hour ->
                            FilterChip(
                                selected = settings.reminderHour == hour,
                                onClick = { onReminderHourChange(hour) },
                                enabled = settings.reminderEnabled,
                                label = { Text("%02d:00".format(hour)) }
                            )
                        }
                    }
                    Text(
                        "Напоминание — локальное уведомление Android (без интернета). На Android 13+ потребуется разрешение на уведомления.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Тема", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(ThemeMode.SYSTEM to "Системная", ThemeMode.LIGHT to "Светлая", ThemeMode.DARK to "Тёмная").forEach { (mode, label) ->
                            FilterChip(selected = settings.theme == mode, onClick = { onThemeChange(mode) }, label = { Text(label) })
                        }
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwitchRow("Вибрация при ответе", settings.vibration, onVibrationChange)
                    SwitchRow("Озвучивание немецких предложений (TTS)", settings.tts, onTtsChange)
                    Text(
                        "TTS работает офлайн через системный синтез речи. Если немецкий голос не установлен, " +
                            "откройте системные настройки и загрузите голос Deutsch (German).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onOpenVoiceSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("Настройки голосов TTS")
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Доступность", fontWeight = FontWeight.Bold)
                    Text(
                        "Интерфейс совместим с TalkBack и крупным шрифтом: у всех кнопок есть описания, " +
                            "элементы не перекрываются, цветовые статусы дублируются текстом («Верно», «Неверно»). " +
                            "Размер шрифта можно изменить в системных настройках.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(onClick = onReplayOnboarding, modifier = Modifier.fillMaxWidth()) {
                        Text("Показать обучение снова")
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Данные", fontWeight = FontWeight.Bold)
                    Text("Добавленные вами слова хранятся в локальной БД и не удаляются при обновлениях словаря.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = onClearStats, modifier = Modifier.fillMaxWidth()) { Text("Очистить историю ответов") }
                    OutlinedButton(onClick = onResetFlashcards, modifier = Modifier.fillMaxWidth()) { Text("Сбросить прогресс флеш-карт") }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
