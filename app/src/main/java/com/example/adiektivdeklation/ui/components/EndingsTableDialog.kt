package com.example.adiektivdeklation.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EndingsTableDialog(onDismiss: () -> Unit) {
    // Each block lists the four cases top-to-bottom; the four endings in a cell
    // follow the order masculine / feminine / neuter / plural.
    val groups = listOf(
        "После der / die / das" to listOf(
            "Nominativ" to "e / e / e / en",
            "Akkusativ" to "en / e / e / en",
            "Dativ" to "en / en / en / en",
            "Genitiv" to "en / en / en / en"
        ),
        "После ein / kein / mein" to listOf(
            "Nominativ" to "er / e / es / en",
            "Akkusativ" to "en / e / es / en",
            "Dativ" to "en / en / en / en",
            "Genitiv" to "en / en / en / en"
        ),
        "Без артикля (сильное склонение)" to listOf(
            "Nominativ" to "er / e / es / e",
            "Akkusativ" to "en / e / es / e",
            "Dativ" to "em / er / em / en",
            "Genitiv" to "en / er / en / er"
        )
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Таблица окончаний") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "В каждой ячейке порядок: мужской / женский / средний / Plural.",
                    style = MaterialTheme.typography.bodySmall
                )
                groups.forEach { (title, rows) ->
                    Spacer(Modifier.height(10.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    rows.forEach { (case, endings) ->
                        Row(Modifier.padding(top = 2.dp)) {
                            Text(
                                case,
                                modifier = Modifier.width(84.dp),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(endings, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Во множественном числе ein не используется — только kein и притяжательные местоимения.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Особые формы: dunkel → dunkle, teuer → teure, sauer → saure, hoch → hohe. " +
                        "Несклоняемые: rosa, lila, prima.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}
