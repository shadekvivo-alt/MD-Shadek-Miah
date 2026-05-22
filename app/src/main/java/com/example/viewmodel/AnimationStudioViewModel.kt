package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.EmotionalTTSManager
import com.example.data.api.Content
import com.example.data.api.GeminiApiClient
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GenerationConfig
import com.example.data.api.Part
import com.example.data.api.ResponseFormat
import com.example.data.api.ScriptScene
import com.example.data.db.AppDatabase
import com.example.data.model.ScriptProject
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnimationStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val dao = db.scriptProjectDao()

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val scenesListAdapter = moshi.adapter<List<ScriptScene>>(
        Types.newParameterizedType(List::class.java, ScriptScene::class.java)
    )

    // UI Input states
    val scriptInput = MutableStateFlow("")
    val projectTitle = MutableStateFlow("")
    val selectedVoice = MutableStateFlow(EmotionalTTSManager.VoiceProfile.ARIF)

    // Status / Operation states
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _loadingStatus = MutableStateFlow("")
    val loadingStatus: StateFlow<String> = _loadingStatus.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Database Projects history list
    private val _savedProjects = MutableStateFlow<List<ScriptProject>>(emptyList())
    val savedProjects: StateFlow<List<ScriptProject>> = _savedProjects.asStateFlow()

    // Compiled animation player states
    private val _parsedScenes = MutableStateFlow<List<ScriptScene>>(emptyList())
    val parsedScenes: StateFlow<List<ScriptScene>> = _parsedScenes.asStateFlow()

    private val _currentSceneIndex = MutableStateFlow(-1)
    val currentSceneIndex: StateFlow<Int> = _currentSceneIndex.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _textSpeakerProgress = MutableStateFlow("")
    val textSpeakerProgress: StateFlow<String> = _textSpeakerProgress.asStateFlow()

    init {
        // Automatically fetch database history on launching ViewModel
        viewModelScope.launch {
            dao.getAllProjects().collectLatest { projects ->
                _savedProjects.value = projects
            }
        }
    }

    // --- Template Presets for Instant Pre-population ---
    val scriptTemplates = listOf(
        TemplateData(
            title = "বনের ছায়া (মাঝরাতের রহস্য)",
            lang = "bangla",
            text = "মাঝরাতে যখন চাঁদটা ঠিক বনের মাথার ওপরে উঠলো, গাছগুলোর অদ্ভুত বিষণ্ণ ছায়া নড়ে উঠলো। অমিত বুক ঢিপঢিপ করতে করতে চারিদিকে তাকালো। কে ওখানে? কোনো উত্তর এলো না, শুধু একটি মৃদু কান্নার শব্দ বাতাস কাঁপিয়ে মিলিয়ে গেল। অত্যন্ত ভয়ানক এক অভিজ্ঞতার মুখোমুখি সে এখন!"
        ),
        TemplateData(
            title = "সাফল্যের চাবিকাঠি (অনুপ্রেরণা)",
            lang = "bangla",
            text = "সাফল্য কিন্তু কোনো জাদুর ছড়ি নয়, বন্ধু। এর জন্য প্রয়োজন প্রতিনিয়ত কঠিন সংগ্রাম, অদম্য ইচ্ছা আর কখনো হাল না ছাড়ার তীব্র প্রতিজ্ঞা। আপনার জয়ের এই যাত্রা আজ থেকেই শুরু হোক। লড়াই করুন, জয় তো আপনারই হবে!"
        ),
        TemplateData(
            title = "The Quantum Nebula (Space Epic)",
            lang = "english",
            text = "Commander David checked his oxygen level. Only two minutes remained. Ahead, the gorgeous quantum nebula expanded like an interstellar dragon. 'Engage hyperdrive!' he shouted, diving into the breathtaking cosmic core. It was the birth of a new galaxy."
        ),
        TemplateData(
            title = "Silicon Dreams (Tech Insight)",
            lang = "english",
            text = "Imagine a processor smaller than a single rain drop, yet capable of calculating billion parameters in a heart beat. Quantum computing is no longer a dream of tomorrow. It is here today, rewriting human destiny under our very eyes."
        )
    )

    data class TemplateData(val title: String, val lang: String, val text: String)

    fun applyTemplate(template: TemplateData) {
        scriptInput.value = template.text
        projectTitle.value = template.title
        val autoVoice = if (template.lang == "bangla") {
            EmotionalTTSManager.VoiceProfile.ARIF
        } else {
            EmotionalTTSManager.VoiceProfile.JOHN
        }
        selectedVoice.value = autoVoice
    }

    // --- API Scene Compilation Logic ---

    fun compileAnimationFromScript(ttsManager: EmotionalTTSManager? = null) {
        val script = scriptInput.value.trim()
        val title = projectTitle.value.trim().ifEmpty { "প্রজেক্ট_${System.currentTimeMillis() % 10000}" }

        if (script.isEmpty()) {
            _errorMessage.value = "অনুগ্রহ করে স্ক্রিপ্ট টেক্সট লিখুন বা একটি টেমপ্লেট নির্বাচন করুন।"
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            _errorMessage.value = null
            _loadingStatus.value = "স্ক্রিপ্ট বিশ্লেষণ করা হচ্ছে... (Gemini AI)"

            val apiKey = BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                _isLoading.value = false
                _errorMessage.value = "Gemini API key is unconfigured. Please add it securely through the Secrets panel of AI Studio UI."
                return@launch
            }

            // Standard payload query using system instructions for JSON structure
            val requestBody = GenerateContentRequest(
                contents = listOf(
                    Content(parts = listOf(Part(text = script)))
                ),
                systemInstruction = Content(parts = listOf(Part(text = GeminiApiClient.buildSystemInstruction()))),
                generationConfig = GenerationConfig(
                    responseMimeType = "application/json",
                    temperature = 0.7f
                )
            )

            try {
                val response = GeminiApiClient.service.generateContent(apiKey, requestBody)
                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: throw Exception("AI returned empty content. Verify request bounds.")

                val parsedResponse = GeminiApiClient.parseScriptResponse(rawText)
                if (parsedResponse == null || parsedResponse.scenes.isEmpty()) {
                    throw Exception("Could not parse the animation scene list JSON structure. Try again.")
                }

                // Scenes generated successfully! Save to DB & load to active preview list
                val scenesJson = scenesListAdapter.toJson(parsedResponse.scenes)
                val newProject = ScriptProject(
                    title = title,
                    rawScript = script,
                    scenesJson = scenesJson,
                    language = if (script.any { it in '\u0980'..'\u09FF' }) "bangla" else "english",
                    voiceId = selectedVoice.value.name
                )
                dao.insertProject(newProject)

                withContext(Dispatchers.Main) {
                    _parsedScenes.value = parsedResponse.scenes
                    _currentSceneIndex.value = 0
                    _isLoading.value = false
                    _loadingStatus.value = ""
                    // Start playback automatically
                    ttsManager?.let { startPlayback(it) }
                }

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    _isLoading.value = false
                    _loadingStatus.value = ""
                    _errorMessage.value = "ত্রুটি ঘটেছে: ${e.localizedMessage ?: "নেটওয়ার্ক কানেকশন পরীক্ষা করুন"}"
                }
            }
        }
    }

    // --- Loading & Deleting DB Projects ---

    fun loadProject(project: ScriptProject) {
        scriptInput.value = project.rawScript
        projectTitle.value = project.title
        try {
            val decoded = scenesListAdapter.fromJson(project.scenesJson)
            if (decoded != null) {
                _parsedScenes.value = decoded
                _currentSceneIndex.value = 0
                _errorMessage.value = null
            }
            // Sync voice selection if valid
            val voiceProfile = EmotionalTTSManager.VoiceProfile.values().find { it.name == project.voiceId }
            if (voiceProfile != null) {
                selectedVoice.value = voiceProfile
            }
        } catch (e: Exception) {
            _errorMessage.value = "প্রজেক্ট লোড করতে ত্রুটি ঘটেছে।"
        }
    }

    fun deleteProject(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteProjectById(id)
        }
    }

    // --- playback Timeline Synchronization Engine ---

    fun startPlayback(ttsManager: EmotionalTTSManager) {
        val scenes = _parsedScenes.value
        if (scenes.isEmpty()) {
            _errorMessage.value = "অনুগ্রহ করে প্রথমে ‘এনিমেশন তৈরি করুন’ বাটনে ক্লিক করুন।"
            return
        }

        // Reset if we reached the end previously
        if (_currentSceneIndex.value < 0 || _currentSceneIndex.value >= scenes.size) {
            _currentSceneIndex.value = 0
        }

        _isPlaying.value = true
        _errorMessage.value = null
        playCurrentScene(ttsManager)
    }

    private fun playCurrentScene(ttsManager: EmotionalTTSManager) {
        val index = _currentSceneIndex.value
        val scenes = _parsedScenes.value
        if (index < 0 || index >= scenes.size || !_isPlaying.value) {
            _isPlaying.value = false
            return
        }

        val scene = scenes[index]
        _textSpeakerProgress.value = scene.text

        // Request the specialized emotional TTS speaking routine
        ttsManager.speakScene(
            scene = scene,
            profile = selectedVoice.value,
            onStart = {
                // Scene began speaking synchronously
                viewModelScope.launch(Dispatchers.Main) {
                    // Update state variables if needed
                }
            },
            onDone = {
                // Sentence successfully cleared. Auto advance timeline!
                viewModelScope.launch(Dispatchers.Main) {
                    if (index + 1 < scenes.size) {
                        _currentSceneIndex.value = index + 1
                        playCurrentScene(ttsManager)
                    } else {
                        // End of playback timeline reached safely
                        _isPlaying.value = false
                        _currentSceneIndex.value = 0
                        _textSpeakerProgress.value = "Timeline Playback Completed."
                    }
                }
            },
            onError = { err ->
                viewModelScope.launch(Dispatchers.Main) {
                    _errorMessage.value = "Speecher error: $err"
                    // Playback failed. Try soft-advancing or pause
                    _isPlaying.value = false
                }
            }
        )
    }

    fun pausePlayback(ttsManager: EmotionalTTSManager) {
        _isPlaying.value = false
        ttsManager.stop()
    }

    fun skipNextScene(ttsManager: EmotionalTTSManager) {
        val scenes = _parsedScenes.value
        if (scenes.isEmpty()) return
        val currentIdx = _currentSceneIndex.value
        if (currentIdx + 1 < scenes.size) {
            _currentSceneIndex.value = currentIdx + 1
            if (_isPlaying.value) {
                playCurrentScene(ttsManager)
            } else {
                _textSpeakerProgress.value = scenes[currentIdx + 1].text
            }
        }
    }

    fun skipPrevScene(ttsManager: EmotionalTTSManager) {
        val scenes = _parsedScenes.value
        if (scenes.isEmpty()) return
        val currentIdx = _currentSceneIndex.value
        if (currentIdx - 1 >= 0) {
            _currentSceneIndex.value = currentIdx - 1
            if (_isPlaying.value) {
                playCurrentScene(ttsManager)
            } else {
                _textSpeakerProgress.value = scenes[currentIdx - 1].text
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
    }
}
