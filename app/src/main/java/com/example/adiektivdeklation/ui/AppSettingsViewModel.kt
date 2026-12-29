package com.example.adiektivdeklation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.adiektivdeklation.di.AppContainer
import com.example.adiektivdeklation.domain.repository.DictionaryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val vibration: Boolean = true,
    val tts: Boolean = true,
    val onboardingDone: Boolean = false,
    val dailyGoal: Int = DEFAULT_DAILY_GOAL,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = DEFAULT_REMINDER_HOUR
) {
    companion object {
        const val DEFAULT_DAILY_GOAL = 20
        const val DEFAULT_REMINDER_HOUR = 19
        val DAILY_GOAL_OPTIONS = listOf(10, 20, 30, 50)
        val REMINDER_HOURS = listOf(8, 12, 18, 19, 20)
    }
}

class AppSettingsViewModel(
    private val repository: DictionaryRepository
) : ViewModel() {
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        viewModelScope.launch {
            _settings.value = AppSettings(
                theme = runCatching { repository.getSetting(KEY_THEME) }.getOrNull()
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
                vibration = repository.getSetting(KEY_VIBRATION) != "false",
                tts = repository.getSetting(KEY_TTS) != "false",
                onboardingDone = repository.getSetting(KEY_ONBOARDING) == "true",
                dailyGoal = repository.getSetting(KEY_DAILY_GOAL)?.toIntOrNull()
                    ?.takeIf { it in AppSettings.DAILY_GOAL_OPTIONS } ?: AppSettings.DEFAULT_DAILY_GOAL,
                reminderEnabled = repository.getSetting(KEY_REMINDER_ENABLED) == "true",
                reminderHour = repository.getSetting(KEY_REMINDER_HOUR)?.toIntOrNull()?.coerceIn(0, 23)
                    ?: AppSettings.DEFAULT_REMINDER_HOUR
            )
        }
    }

    fun setTheme(theme: ThemeMode) = update(KEY_THEME, theme.name) { it.copy(theme = theme) }
    fun setVibration(enabled: Boolean) = update(KEY_VIBRATION, enabled.toString()) { it.copy(vibration = enabled) }
    fun setTts(enabled: Boolean) = update(KEY_TTS, enabled.toString()) { it.copy(tts = enabled) }
    fun completeOnboarding() = update(KEY_ONBOARDING, "true") { it.copy(onboardingDone = true) }
    fun resetOnboarding() = update(KEY_ONBOARDING, "false") { it.copy(onboardingDone = false) }
    fun setDailyGoal(goal: Int) = update(KEY_DAILY_GOAL, goal.toString()) { it.copy(dailyGoal = goal) }
    fun setReminder(enabled: Boolean) = update(KEY_REMINDER_ENABLED, enabled.toString()) { it.copy(reminderEnabled = enabled) }
    fun setReminderHour(hour: Int) = update(KEY_REMINDER_HOUR, hour.toString()) { it.copy(reminderHour = hour) }

    private fun update(key: String, value: String, transform: (AppSettings) -> AppSettings) {
        _settings.value = transform(_settings.value)
        viewModelScope.launch { repository.putSetting(key, value) }
    }

    companion object {
        const val KEY_THEME = "theme"
        const val KEY_VIBRATION = "vibration"
        const val KEY_TTS = "tts"
        const val KEY_ONBOARDING = "onboarding_done"
        const val KEY_DAILY_GOAL = "daily_goal"
        const val KEY_REMINDER_ENABLED = "reminder_enabled"
        const val KEY_REMINDER_HOUR = "reminder_hour"

        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = requireNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val container = (app as android.app.Application).let {
                    (it as? HasContainer)?.container ?: AppContainer.get(it).also { c -> (it as HasContainer).container = c }
                }
                return AppSettingsViewModel(container.repository) as T
            }
        }
    }
}
