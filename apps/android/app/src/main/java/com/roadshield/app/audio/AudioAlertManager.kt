package com.roadshield.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.roadshield.app.data.VoiceProfile
import java.util.Locale
import java.util.UUID

/**
 * Manages audio-first voice alerts with transient audio ducking so Road Shield
 * coexists smoothly with Spotify, podcasts, and foreground navigation apps.
 */
class AudioAlertManager(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = null
    private var ready = false

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(audioAttributes)
        .setOnAudioFocusChangeListener { /* transient ducking */ }
        .build()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Locale.US
                tts?.setAudioAttributes(audioAttributes)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        audioManager.abandonAudioFocusRequest(focusRequest)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        audioManager.abandonAudioFocusRequest(focusRequest)
                    }
                })
            }
        }
    }

    fun speakAlert(text: String, profile: VoiceProfile = VoiceProfile.US_STANDARD) {
        if (!ready) return
        applyVoiceProfile(profile)
        val result = audioManager.requestAudioFocus(focusRequest)
        if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            tts?.speak(text, TextToSpeech.QUEUE_ADD, null, UUID.randomUUID().toString())
        }
    }

    private fun applyVoiceProfile(profile: VoiceProfile) {
        val engine = tts ?: return
        engine.setSpeechRate(1.0f)
        engine.setPitch(1.0f)
        when (profile) {
            VoiceProfile.US_STANDARD -> engine.language = Locale.US
            VoiceProfile.US_CRISP -> {
                engine.language = Locale.US
                engine.setSpeechRate(1.12f)
                engine.setPitch(1.08f)
            }
            VoiceProfile.US_CALM -> {
                engine.language = Locale.US
                engine.setSpeechRate(0.94f)
                engine.setPitch(0.84f)
            }
            VoiceProfile.UK_ENGLISH -> engine.language = Locale.UK
            VoiceProfile.ES -> engine.language = Locale.forLanguageTag("es-US")
            VoiceProfile.ZH_TW -> engine.language = Locale.TAIWAN
            VoiceProfile.ZH_CN -> engine.language = Locale.SIMPLIFIED_CHINESE
            VoiceProfile.HI -> engine.language = Locale.forLanguageTag("hi-IN")
            VoiceProfile.AR -> engine.language = Locale.forLanguageTag("ar")
            VoiceProfile.FR -> engine.language = Locale.FRANCE
            VoiceProfile.PT -> engine.language = Locale.forLanguageTag("pt-BR")
            VoiceProfile.JA -> engine.language = Locale.JAPAN
            VoiceProfile.KO -> engine.language = Locale.KOREA
            VoiceProfile.VI -> engine.language = Locale.forLanguageTag("vi-VN")
        }
    }

    fun shutdown() {
        audioManager.abandonAudioFocusRequest(focusRequest)
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
