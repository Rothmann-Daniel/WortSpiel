package com.example.adiektivdeklation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(counts: Triple<Int, Int, Int>, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopAppBar(title = { Text("О программе") }, navigationIcon = { TextButton(onClick = onBack) { Text("← Назад") } })
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Тренажёр немецких прилагательных", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Версия 1.0. Работает полностью офлайн и не запрашивает доступ к интернету. " +
                    "Разрешение на уведомления используется только для локальных напоминаний о тренировке."
            )
            Text("Словарь", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Существительные: ${counts.first} · Глаголы: ${counts.third} · Прилагательные: ${counts.second} (фактическое число записей в БД).")
            Text("Источники данных", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            listOf(
                "Викисловарь (Wiktionary) — https://www.wiktionary.org, лицензия CC BY-SA 4.0",
                "kaikki.org (machine-readable Wiktionary, wiktextract, Tatu Ylonen) — CC BY-SA 4.0",
                "wordhoard-de.csv (natema/wordhoard, частотность, CEFR, род и формы) — CC BY-SA 4.0",
                "Konjugieren / KaikkiVerbs (kreaton/Konjugieren, полные таблицы спряжения) — CC BY-SA 4.0",
                "@langle/ru-de (stkhat/langle, переводы из таблиц переводов Викисловаря) — CC BY-SA 4.0"
            ).forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            Text(
                "Данные адаптированы: отобраны частотные слова, проверены род, формы и переводы, " +
                    "исключены грубые и разговорные значения. Производные данные распространяются на условиях CC BY-SA 4.0.",
                style = MaterialTheme.typography.bodySmall
            )
            Text("Ограничения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Управление глаголов (Valenz) заполнено только для проверенных вручную записей; " +
                    "для части глаголов с парным вспомогательным глаголом (haben/sein) в данные включён основной вариант Perfekt."
            )
        }
    }
}
