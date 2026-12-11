package com.example.notifications

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class RitualAudioPlayer(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false

    private val _speakingItemId = MutableStateFlow<String?>(null)
    val speakingItemId: StateFlow<String?> = _speakingItemId.asStateFlow()

    override fun onInit(status: Int) {
        isReady = status == TextToSpeech.SUCCESS
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _speakingItemId.value = utteranceId
            }

            override fun onDone(utteranceId: String?) {
                if (_speakingItemId.value == utteranceId) {
                    _speakingItemId.value = null
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (_speakingItemId.value == utteranceId) {
                    _speakingItemId.value = null
                }
            }
        })
    }

    fun speak(itemId: String, text: String, language: AppLanguage) {
        if (!isReady) return
        val locale = Locale.forLanguageTag(language.ttsLanguageTag)
        val availability = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            tts?.language = locale
        } else {
            tts?.language = Locale.ENGLISH
        }
        tts?.setSpeechRate(0.92f)
        _speakingItemId.value = itemId
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, itemId)
    }

    fun stop() {
        tts?.stop()
        _speakingItemId.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
