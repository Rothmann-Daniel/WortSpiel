package com.example.adiektivdeklation

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.adiektivdeklation.domain.model.AnswerResult
import com.example.adiektivdeklation.reminder.ReminderScheduler
import com.example.adiektivdeklation.ui.AppSettingsViewModel
import com.example.adiektivdeklation.ui.FlashcardsViewModel
import com.example.adiektivdeklation.ui.GermanTts
import com.example.adiektivdeklation.ui.TrainerViewModel
import com.example.adiektivdeklation.ui.WordsViewModel
import com.example.adiektivdeklation.ui.screens.AboutScreen
import com.example.adiektivdeklation.ui.screens.FlashcardsScreen
import com.example.adiektivdeklation.ui.screens.OnboardingScreen
import com.example.adiektivdeklation.ui.screens.SettingsScreen
import com.example.adiektivdeklation.ui.screens.StatsScreen
import com.example.adiektivdeklation.ui.screens.TrainerScreen
import com.example.adiektivdeklation.ui.screens.WordsScreen
import com.example.adiektivdeklation.ui.theme.AdiektivdeklationTheme
import com.example.adiektivdeklation.widget.AdjektivWidgetProvider
import com.example.adiektivdeklation.widget.WidgetSummary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val vm: TrainerViewModel = viewModel(factory = TrainerViewModel.Factory)
            val settingsVm: AppSettingsViewModel = viewModel(factory = AppSettingsViewModel.Factory)
            val flashcardsVm: FlashcardsViewModel = viewModel(factory = FlashcardsViewModel.Factory)
            val wordsVm: WordsViewModel = viewModel(factory = WordsViewModel.Factory)

            val state by vm.uiState.collectAsState()
            val counts by vm.dictionaryCounts.collectAsState()
            val settings by settingsVm.settings.collectAsState()
            val flashcardsState by flashcardsVm.uiState.collectAsState()
            val wordsState by wordsVm.uiState.collectAsState()

            var screen by rememberSaveable { mutableStateOf("trainer") }
            var onboardingPage by rememberSaveable { mutableIntStateOf(0) }

            val tts = remember { GermanTts(context) { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() } }
            DisposableEffect(Unit) {
                onDispose { tts.shutdown() }
            }
            val vibrator = remember { context.getSystemService(Vibrator::class.java) }
            var lastVibrated by remember { mutableStateOf<AnswerResult?>(null) }
            LaunchedEffect(state.result) {
                val result = state.result
                if (result != null && result !== lastVibrated) {
                    lastVibrated = result
                    if (settings.vibration && vibrator?.hasVibrator() == true && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        runCatching { vibrator.vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE)) }
                    }
                }
            }

            // Keep the home-screen widget and reminder text in sync with the latest progress.
            LaunchedEffect(
                state.stats.totalAnswered, state.stats.successPercent, state.stats.bestStreak,
                state.answeredToday, state.dailyGoal, settings.reminderEnabled, settings.reminderHour
            ) {
                WidgetSummary.save(
                    context,
                    WidgetSummary(
                        answeredToday = state.answeredToday,
                        dailyGoal = state.dailyGoal,
                        bestStreak = state.stats.bestStreak,
                        accuracyPercent = state.stats.successPercent,
                        totalAnswered = state.stats.totalAnswered
                    )
                )
                AdjektivWidgetProvider.updateAll(context)
            }

            // (Re)schedule or cancel the local daily reminder whenever its settings change.
            LaunchedEffect(settings.reminderEnabled, settings.reminderHour) {
                if (settings.reminderEnabled) ReminderScheduler.schedule(context, settings.reminderHour)
                else ReminderScheduler.cancel(context)
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    settingsVm.setReminder(true)
                    ReminderScheduler.schedule(context, settingsVm.settings.value.reminderHour)
                    Toast.makeText(context, "Напоминание включено", Toast.LENGTH_SHORT).show()
                } else {
                    settingsVm.setReminder(false)
                    ReminderScheduler.cancel(context)
                    Toast.makeText(context, "Без разрешения на уведомления напоминание невозможно", Toast.LENGTH_LONG).show()
                }
            }

            fun speak(text: String) {
                if (settings.tts) tts.speak(text)
            }

            fun requestReminder(enabled: Boolean) {
                if (!enabled) {
                    settingsVm.setReminder(false)
                    ReminderScheduler.cancel(context)
                    return
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderScheduler.hasNotificationPermission(context)) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    settingsVm.setReminder(true)
                    ReminderScheduler.schedule(context, settingsVm.settings.value.reminderHour)
                }
            }

            suspend fun refreshAfterWordChange() {
                vm.reloadDictionary()
                flashcardsVm.reload()
            }

            AdiektivdeklationTheme(themeMode = settings.theme) {
                if (!settings.onboardingDone) {
                    OnboardingScreen(
                        page = onboardingPage,
                        onNext = { onboardingPage = 1 },
                        onFinish = { settingsVm.completeOnboarding() },
                        onSkip = { settingsVm.completeOnboarding() }
                    )
                } else when (screen) {
                    "stats" -> StatsScreen(
                        stats = state.stats,
                        onBack = { screen = "trainer" },
                        dailyGoal = state.dailyGoal,
                        answeredToday = state.answeredToday,
                        achievements = state.achievements
                    )
                    "about" -> AboutScreen(counts = counts, onBack = { screen = "trainer" })
                    "flashcards" -> FlashcardsScreen(
                        state = flashcardsState,
                        onBack = { screen = "trainer" },
                        onModeChange = flashcardsVm::setMode,
                        onFlip = flashcardsVm::flip,
                        onGrade = { remembered ->
                            flashcardsVm.grade(remembered)
                            if (settings.vibration && vibrator?.hasVibrator() == true && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                runCatching { vibrator.vibrate(VibrationEffect.createOneShot(20, 60)) }
                            }
                        },
                        onResetProgress = flashcardsVm::resetProgress
                    )
                    "words" -> WordsScreen(
                        state = wordsState,
                        onBack = { screen = "trainer" },
                        onTabChange = wordsVm::setTab,
                        onQueryChange = wordsVm::setQuery,
                        onAddNoun = { item -> scope.launch { wordsVm.addNoun(item); refreshAfterWordChange() } },
                        onAddAdjective = { item -> scope.launch { wordsVm.addAdjective(item); refreshAfterWordChange() } },
                        onAddVerb = { item -> scope.launch { wordsVm.addVerb(item); refreshAfterWordChange() } },
                        onUpdateNoun = { item -> scope.launch { wordsVm.updateNoun(item); refreshAfterWordChange() } },
                        onUpdateAdjective = { item -> scope.launch { wordsVm.updateAdjective(item); refreshAfterWordChange() } },
                        onUpdateVerb = { item -> scope.launch { wordsVm.updateVerb(item); refreshAfterWordChange() } },
                        onDelete = { kind, id -> scope.launch { wordsVm.delete(kind, id); refreshAfterWordChange() } },
                        onTogglePriority = { kind, id, priority ->
                            scope.launch {
                                wordsVm.setPriority(kind, id, priority)
                                refreshAfterWordChange()
                            }
                        },
                        onPreviewImport = wordsVm::previewImport,
                        onCommitImport = { scope.launch { wordsVm.commitImport(); refreshAfterWordChange() } },
                        onDismissImport = wordsVm::dismissImportPreview,
                        onClearMessage = wordsVm::clearMessage,
                        onExportJson = wordsVm::exportJson,
                        onExportCsv = wordsVm::exportCsv
                    )
                    "settings" -> SettingsScreen(
                        settings = settings,
                        onBack = { screen = "trainer" },
                        onThemeChange = settingsVm::setTheme,
                        onVibrationChange = settingsVm::setVibration,
                        onTtsChange = settingsVm::setTts,
                        onOpenVoiceSettings = { context.startActivity(GermanTts.voiceSettingsIntent()) },
                        onReplayOnboarding = {
                            onboardingPage = 0
                            settingsVm.resetOnboarding()
                        },
                        onClearStats = {
                            scope.launch {
                                com.example.adiektivdeklation.di.AppContainer.get(context).repository.clearStats()
                                vm.refreshStatsPublic()
                                Toast.makeText(context, "История ответов очищена", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onResetFlashcards = flashcardsVm::resetProgress,
                        onDailyGoalChange = { goal ->
                            settingsVm.setDailyGoal(goal)
                            scope.launch { vm.refreshStatsPublic() }
                        },
                        onReminderChange = ::requestReminder,
                        onReminderHourChange = { hour -> settingsVm.setReminderHour(hour) }
                    )
                    else -> TrainerScreen(
                        state = state,
                        onToggleCase = vm::toggleCase,
                        onToggleArticleType = vm::toggleArticleType,
                        onToggleNumber = vm::toggleNumber,
                        onToggleGender = vm::toggleGender,
                        onInputChange = vm::setInput,
                        onSubmit = vm::submitAnswer,
                        onDontKnow = vm::dontKnow,
                        onNext = vm::nextCard,
                        onShowEndings = vm::toggleEndingsTable,
                        onDismissEndings = vm::toggleEndingsTable,
                        onOpenStats = { screen = "stats" },
                        onOpenAbout = { screen = "about" },
                        onAnswerModeChange = vm::setAnswerMode,
                        onToggleErrorOnly = vm::toggleErrorOnly,
                        onSpeak = ::speak,
                        onOpenFlashcards = { screen = "flashcards" },
                        onOpenWords = { screen = "words" },
                        onOpenSettings = { screen = "settings" }
                    )
                }
            }
        }
    }
}
