package com.example.adiektivdeklation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(page: Int, onNext: () -> Unit, onFinish: () -> Unit, onSkip: () -> Unit) {
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopAppBar(
            title = { Text("Добро пожаловать") },
            actions = { OutlinedButton(onClick = onSkip) { Text("Пропустить") } }
        )
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Шаг ${page + 1} из 2", style = MaterialTheme.typography.labelLarge)
                    if (page == 0) {
                        Text("Тренировка склонения прилагательных", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(
                            "Выберите падеж, тип артикля, число и род. Набор фильтров никогда не бывает пустым: " +
                                "в Singular доступны все три рода, в Plural род не используется, а артикль ein не встречается.",
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Кнопка «?» открывает полную таблицу окончаний, а раздел «Статистика» показывает успехи по падежам и родам.",
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
                        )
                    } else {
                        Text("Как отвечать", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(
                            "Впишите форму прилагательного или выберите вариант. Кнопки ä, ö, ü, ß помогают вводить умляуты; " +
                                "написание ae/oe/ue/ss тоже принимается с подсказкой.",
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "«Не знаю» не считается ошибкой, но карточка вернётся позже. Доступны флеш-карты Лейтнера, " +
                                "режим «Только ошибки», свои слова и офлайн-озвучка.",
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = if (page == 0) onNext else onFinish,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (page == 0) "Далее" else "Начать") }
                }
            }
        }
    }
}
