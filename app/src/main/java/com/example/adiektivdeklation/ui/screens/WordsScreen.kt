package com.example.adiektivdeklation.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Verb
import com.example.adiektivdeklation.domain.usecase.ImportFormat
import com.example.adiektivdeklation.ui.WordTab
import com.example.adiektivdeklation.ui.WordsUiState
import kotlinx.coroutines.launch

data class WordFormPrefill(
    val id: Long = 0,
    val lemma: String = "",
    val translation: String = "",
    val gender: Gender = Gender.MASCULINE,
    val plural: String = "",
    val genitive: String = "",
    val category: String = "object",
    val level: String = "A1",
    val pres3: String = "",
    val perfekt: String = "",
    val praeteritum: String = "",
    val auxiliary: String = "haben"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordsScreen(
    state: WordsUiState,
    onBack: () -> Unit,
    onTabChange: (WordTab) -> Unit,
    onQueryChange: (String) -> Unit,
    onAddNoun: (Noun) -> Unit,
    onAddAdjective: (Adjective) -> Unit,
    onAddVerb: (Verb) -> Unit,
    onUpdateNoun: (Noun) -> Unit,
    onUpdateAdjective: (Adjective) -> Unit,
    onUpdateVerb: (Verb) -> Unit,
    onDelete: (String, Long) -> Unit,
    onTogglePriority: (String, Long, Boolean) -> Unit,
    onPreviewImport: (String, ImportFormat) -> Unit,
    onCommitImport: () -> Unit,
    onDismissImport: () -> Unit,
    onClearMessage: () -> Unit,
    onExportJson: suspend () -> String,
    onExportCsv: suspend () -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WordFormPrefill?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val name = context.contentResolver.getFileName(uri).orEmpty()
            val format = if (name.lowercase().endsWith(".csv")) ImportFormat.CSV else ImportFormat.JSON
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            onPreviewImport(text, format)
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = context.contentResolver.getFileName(uri).orEmpty()
        scope.launch {
            val text = if (name.lowercase().endsWith(".csv")) onExportCsv() else onExportJson()
            context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopAppBar(
            title = { Text("Словарь") },
            navigationIcon = { TextButton(onClick = onBack) { Text("← Назад") } }
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Всего: ${state.nouns.size} сущ. · ${state.adjectives.size} прил. · ${state.verbs.size} глаг.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Ваши слова: ${state.userNounCount} сущ. · ${state.userAdjectiveCount} прил. · ${state.userVerbCount} глаг.",
                style = MaterialTheme.typography.bodyMedium
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = state.tab == WordTab.NOUNS, onClick = { onTabChange(WordTab.NOUNS) }, label = { Text("Существительные") })
                FilterChip(selected = state.tab == WordTab.ADJECTIVES, onClick = { onTabChange(WordTab.ADJECTIVES) }, label = { Text("Прилагательные") })
                FilterChip(selected = state.tab == WordTab.VERBS, onClick = { onTabChange(WordTab.VERBS) }, label = { Text("Глаголы") })
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                label = { Text("Поиск по немецкому или русскому слову") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        editing = null
                        showAdd = !showAdd
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (showAdd) "Скрыть форму" else "Добавить слово")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/csv", "text/plain")) },
                    modifier = Modifier.weight(1f)
                ) { Text("Импорт") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { exportLauncher.launch("adjektivtrainer-user-words.json") }, modifier = Modifier.weight(1f)) {
                    Text("Экспорт JSON")
                }
                OutlinedButton(onClick = { exportLauncher.launch("adjektivtrainer-user-words.csv") }, modifier = Modifier.weight(1f)) {
                    Text("Экспорт CSV")
                }
            }

            if (state.message != null) {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(state.message, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearMessage) { Text("OK") }
                    }
                }
            }

            val preview = state.importPreview
            if (preview != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Предпросмотр импорта", fontWeight = FontWeight.Bold)
                        Text("Готово к добавлению: ${preview.validCount} (сущ. ${preview.nouns.size}, прил. ${preview.adjectives.size}, глаг. ${preview.verbs.size})")
                        Text("Ошибок: ${preview.errors.size}")
                        preview.errors.take(15).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onCommitImport, enabled = preview.validCount > 0) { Text("Добавить валидные") }
                            OutlinedButton(onClick = onDismissImport) { Text("Отмена") }
                        }
                    }
                }
            }

            val edit = editing
            if (showAdd || edit != null) {
                key(edit?.id ?: 0L, state.tab) {
                    AddWordForm(
                        tab = state.tab,
                        prefill = edit ?: WordFormPrefill(),
                        isEditing = edit != null,
                        onAddNoun = { onAddNoun(it); showAdd = false },
                        onAddAdjective = { onAddAdjective(it); showAdd = false },
                        onAddVerb = { onAddVerb(it); showAdd = false },
                        onUpdateNoun = { onUpdateNoun(it); editing = null },
                        onUpdateAdjective = { onUpdateAdjective(it); editing = null },
                        onUpdateVerb = { onUpdateVerb(it); editing = null },
                        onCancelEdit = { editing = null }
                    )
                }
            }

            val q = state.query.trim().lowercase()
            when (state.tab) {
                WordTab.NOUNS -> {
                    val list = state.nouns.filter { q.isEmpty() || it.lemma.contains(q, true) || it.translationRu.contains(q, true) }
                    Text("Найдено: ${list.size} (показаны первые 60)", style = MaterialTheme.typography.labelLarge)
                    list.take(60).forEach { n ->
                        WordRow(
                            title = "${articleOf(n.gender)} ${n.lemma} — ${n.translationRu}",
                            subtitle = listOfNotNull(
                                n.gender.labelRu,
                                n.plural?.let { "Plural: $it" },
                                n.genitive?.let { "Genitiv: $it" },
                                n.level
                            ).joinToString(" · "),
                            isPriority = n.isPriority,
                            onTogglePriority = { onTogglePriority("noun", n.id, !n.isPriority) },
                            onEdit = if (n.isUserCreated) ({
                                showAdd = false
                                editing = WordFormPrefill(
                                    id = n.id, lemma = n.lemma, translation = n.translationRu,
                                    gender = n.gender, plural = n.plural.orEmpty(), genitive = n.genitive.orEmpty(),
                                    category = n.category, level = n.level
                                )
                            }) else null,
                            onDelete = if (n.isUserCreated) ({ onDelete("noun", n.id) }) else null
                        )
                    }
                }
                WordTab.ADJECTIVES -> {
                    val list = state.adjectives.filter { q.isEmpty() || it.lemma.contains(q, true) || it.translationRu.contains(q, true) }
                    Text("Найдено: ${list.size} (показаны первые 60)", style = MaterialTheme.typography.labelLarge)
                    list.take(60).forEach { a ->
                        WordRow(
                            title = "${a.lemma} — ${a.translationRu}",
                            subtitle = listOfNotNull(a.categories.joinToString(", ").takeIf { it.isNotBlank() }, a.level).joinToString(" · "),
                            isPriority = a.isPriority,
                            onTogglePriority = { onTogglePriority("adjective", a.id, !a.isPriority) },
                            onEdit = if (a.isUserCreated) ({
                                showAdd = false
                                editing = WordFormPrefill(
                                    id = a.id, lemma = a.lemma, translation = a.translationRu,
                                    category = a.categories.joinToString(",").ifBlank { "object" }, level = a.level
                                )
                            }) else null,
                            onDelete = if (a.isUserCreated) ({ onDelete("adjective", a.id) }) else null
                        )
                    }
                }
                WordTab.VERBS -> {
                    val list = state.verbs.filter { q.isEmpty() || it.infinitive.contains(q, true) || it.translationRu.contains(q, true) }
                    Text("Найдено: ${list.size} (показаны первые 60)", style = MaterialTheme.typography.labelLarge)
                    list.take(60).forEach { v ->
                        WordRow(
                            title = "${v.infinitive} — ${v.translationRu}",
                            subtitle = listOfNotNull(v.praesens3, v.perfekt, v.praeteritum, v.auxiliary, v.level).joinToString(" · "),
                            isPriority = v.isPriority,
                            onTogglePriority = { onTogglePriority("verb", v.id, !v.isPriority) },
                            onEdit = if (v.isUserCreated) ({
                                showAdd = false
                                editing = WordFormPrefill(
                                    id = v.id, lemma = v.infinitive, translation = v.translationRu,
                                    level = v.level, pres3 = v.praesens3.orEmpty(), perfekt = v.perfekt,
                                    praeteritum = v.praeteritum, auxiliary = v.auxiliary
                                )
                            }) else null,
                            onDelete = if (v.isUserCreated) ({ onDelete("verb", v.id) }) else null
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordRow(
    title: String,
    subtitle: String,
    isPriority: Boolean,
    onTogglePriority: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onTogglePriority) {
                    Text(if (isPriority) "★ В приоритете" else "☆ В приоритет")
                }
                if (onEdit != null) {
                    TextButton(onClick = onEdit) { Text("Изменить") }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Удалить") }
                }
            }
        }
    }
}

@Composable
private fun AddWordForm(
    tab: WordTab,
    prefill: WordFormPrefill,
    isEditing: Boolean,
    onAddNoun: (Noun) -> Unit,
    onAddAdjective: (Adjective) -> Unit,
    onAddVerb: (Verb) -> Unit,
    onUpdateNoun: (Noun) -> Unit,
    onUpdateAdjective: (Adjective) -> Unit,
    onUpdateVerb: (Verb) -> Unit,
    onCancelEdit: () -> Unit
) {
    var lemma by remember { mutableStateOf(prefill.lemma) }
    var translation by remember { mutableStateOf(prefill.translation) }
    var gender by remember { mutableStateOf(prefill.gender) }
    var plural by remember { mutableStateOf(prefill.plural) }
    var genitive by remember { mutableStateOf(prefill.genitive) }
    var category by remember { mutableStateOf(prefill.category) }
    var level by remember { mutableStateOf(prefill.level) }
    var pres3 by remember { mutableStateOf(prefill.pres3) }
    var perfekt by remember { mutableStateOf(prefill.perfekt) }
    var praeteritum by remember { mutableStateOf(prefill.praeteritum) }
    var auxiliary by remember { mutableStateOf(prefill.auxiliary) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (isEditing) "Редактирование слова" else "Новое слово", fontWeight = FontWeight.Bold)
            OutlinedTextField(value = lemma, onValueChange = { lemma = it }, label = { Text("Немецкое слово (инфинитив / лемма)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = translation, onValueChange = { translation = it }, label = { Text("Перевод на русский") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = level, onValueChange = { level = it.uppercase() }, label = { Text("Уровень: A1, A2, B1, B2") }, singleLine = true)

            if (tab == WordTab.NOUNS) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.shortDe) })
                    }
                }
                OutlinedTextField(value = plural, onValueChange = { plural = it }, label = { Text("Plural (например, Tische)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = genitive, onValueChange = { genitive = it }, label = { Text("Genitiv Singular (например, des Tisches)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Категория: person, food, object, place, furniture, animal, idea, time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            if (tab == WordTab.ADJECTIVES) {
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Категории через запятую: person, food, object, place, furniture, animal, idea, time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            if (tab == WordTab.VERBS) {
                OutlinedTextField(value = pres3, onValueChange = { pres3 = it }, label = { Text("Präsens, er/sie/es") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = perfekt, onValueChange = { perfekt = it }, label = { Text("Perfekt (например, hat gemacht)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = praeteritum, onValueChange = { praeteritum = it }, label = { Text("Präteritum (например, machte)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = auxiliary, onValueChange = { auxiliary = it }, label = { Text("Вспомогательный: haben / sein") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val categories = category.split(",", ";", " ").map { it.trim().lowercase() }.filter { it.isNotBlank() }
                        when (tab) {
                            WordTab.NOUNS -> {
                                val noun = Noun(
                                    id = prefill.id, lemma = lemma.trim(), gender = gender,
                                    plural = plural.trim().ifEmpty { null }, genitive = genitive.trim().ifEmpty { null },
                                    category = category.trim().lowercase(), level = level.trim().uppercase().ifEmpty { "A1" },
                                    translationRu = translation.trim(), isUserCreated = true
                                )
                                if (isEditing) onUpdateNoun(noun) else onAddNoun(noun)
                            }
                            WordTab.ADJECTIVES -> {
                                val adj = Adjective(
                                    id = prefill.id, lemma = lemma.trim(), translationRu = translation.trim(),
                                    categories = categories, level = level.trim().uppercase().ifEmpty { "A1" },
                                    isUserCreated = true
                                )
                                if (isEditing) onUpdateAdjective(adj) else onAddAdjective(adj)
                            }
                            WordTab.VERBS -> {
                                val verb = Verb(
                                    id = prefill.id, infinitive = lemma.trim(), translationRu = translation.trim(),
                                    praesens3 = pres3.trim().ifEmpty { null }, perfekt = perfekt.trim(),
                                    praeteritum = praeteritum.trim(), auxiliary = auxiliary.trim().lowercase(),
                                    level = level.trim().uppercase().ifEmpty { "A1" }, isUserCreated = true
                                )
                                if (isEditing) onUpdateVerb(verb) else onAddVerb(verb)
                            }
                        }
                    },
                    enabled = lemma.isNotBlank() && translation.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { Text(if (isEditing) "Сохранить изменения" else "Сохранить слово") }
                if (isEditing) {
                    OutlinedButton(onClick = onCancelEdit) { Text("Отмена") }
                }
            }
        }
    }
}

private fun articleOf(gender: Gender): String = when (gender) {
    Gender.MASCULINE -> "der"
    Gender.FEMININE -> "die"
    Gender.NEUTER -> "das"
}

private fun android.content.ContentResolver.getFileName(uri: android.net.Uri): String? =
    query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
        } else null
    }
