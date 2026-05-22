package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.api.ScriptScene
import java.util.Locale

class EmotionalTTSManager(private val context: Context, private val onInitCompleted: (Boolean) -> Unit) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    // Voice Profiles with unique pitch/speed multipliers to enrich TTS variety
    enum class VoiceProfile(
        val displayName: String,
        val langName: String,
        val preferredLang: String, // "bangla" or "english"
        val basePitch: Float,
        val baseSpeed: Float,
        val descBng: String
    ) {
        ARIF("Arif (আরিফ)", "Bangla Creator (Male)", "bangla", 0.92f, 1.05f, "গভীর ও আকর্ষণীয় পুরুষ কণ্ঠ"),
        ZARA("Zara (জারা)", "Bangla Storyteller (Female)", "bangla", 1.12f, 0.96f, "মিষ্টি ও ছন্দময় নারী কণ্ঠ"),
        JOHN("John", "English Tech Guru (Male)", "english", 0.95f, 1.10f, "Energetic & impactful review voice"),
        EMMA("Emma", "English Docu Host (Female)", "english", 1.12f, 1.02f, "Clear, natural, and friendly storyteller")
    }

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            // Default to US and check Bangla support
            tts?.setLanguage(Locale.US)
            onInitCompleted(true)
        } else {
            isInitialized = false
            onInitCompleted(false)
        }
    }

    /**
     * Auto-detect if text has Bangla characters and switch TTS locale accordingly
     */
    private fun autoSelectLanguage(text: String): Locale {
        val hasBangla = text.any { it in '\u0980'..'\u09FF' }
        return if (hasBangla) {
            Locale("bn", "BD")
        } else {
            Locale.US
        }
    }

    /**
     * Speaks a scene with modified emotion speed/pitch + character base configurations
     */
    fun speakScene(
        scene: ScriptScene,
        profile: VoiceProfile,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isInitialized || tts == null) {
            onError("TTS system not ready yet.")
            return
        }

        // 1. Detect and set the language
        val resolvedLocale = autoSelectLanguage(scene.text)
        val langResult = tts?.setLanguage(resolvedLocale)
        if (langResult == TextToSpeech.LANG_NOT_SUPPORTED || langResult == TextToSpeech.LANG_MISSING_DATA) {
            // Fallback: try default Locale for language
            if (resolvedLocale.language == "bn") {
                tts?.setLanguage(Locale("bn"))
            } else {
                tts?.setLanguage(Locale.US)
            }
        }

        // 2. Modulate voice pitch and speed based on Scene Emotion + Voice Profile Base multipliers
        val finalPitch = scene.pitch * profile.basePitch
        val finalSpeed = scene.speed * profile.baseSpeed

        tts?.setPitch(finalPitch.coerceIn(0.5f, 2.0f))
        tts?.setSpeechRate(finalSpeed.coerceIn(0.5f, 2.0f))

        // 3. Register speech event listeners for timeline synchronization
        val utteranceId = "Scene_${scene.text.hashCode()}"
        
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                if (id == utteranceId) {
                    onStart()
                }
            }

            override fun onDone(id: String?) {
                if (id == utteranceId) {
                    onDone()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == utteranceId) {
                    onError("Speech utterance error.")
                }
            }

            override fun onError(id: String?, errorCode: Int) {
                if (id == utteranceId) {
                    onError("Speech error code: $errorCode")
                }
            }
        })

        // 4. Fire the voice speech
        val params = android.os.Bundle()
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        tts?.speak(scene.text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    fun stop() {
        if (isInitialized) {
            tts?.stop()
        }
    }

    fun shutdown() {
        if (tts != null) {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }
}
