package com.example.adiektivdeklation.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Offline German text-to-speech wrapper. Uses system TTS voices installed on
 * the device; no network access is requested or used.
 */
class GermanTts(
    context: Context,
    private val onError: (String) -> Unit = {}
) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context, this)
    private var ready = false
    private var languageAvailable = false

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            onError("TTS не запущен на устройстве")
            return
        }
        val result = tts.setLanguage(Locale.GERMAN)
        languageAvailable = result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED
        ready = languageAvailable
        if (!languageAvailable) {
            onError("Немецкий голос не установлен. Откройте «Настройки → Система → Язык и ввод → Синтез речи» и загрузите немецкий голос.")
        }
    }

    fun speak(text: String) {
        if (!ready) return
        tts.stop()
        val params = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "de") }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "de")
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }

    companion object {
        /** Opens system TTS settings where the user can install German voice data. */
        fun voiceSettingsIntent(): Intent =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Intent("com.android.settings.TTS_SETTINGS")
            else Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
    }
}
