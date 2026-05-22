package com.example.data.api

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Local Story Scene Model Representing Parsed Scripts ---

@JsonClass(generateAdapter = true)
data class ScriptScene(
    val text: String,
    val emotion: String,              // excited, happy, sad, dramatic, serious, whispering, suspenseful
    val visualTitle: String,
    val themeStyle: String,           // space, nature, nature_dark, tech, history, abstract, dramatic
    val avatarExpression: String,     // talking_happy, talking_sad, talking_excited, talking_serious, talking_mysterious
    val pitch: Float,                 // Speech pitch multiplier: 0.85 to 1.25
    val speed: Float                  // Speech rate multiplier: 0.8 to 1.3
)

@JsonClass(generateAdapter = true)
data class GeminiScriptResponse(
    val scenes: List<ScriptScene>
)

// --- Gemini API REST Payload Structures ---

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class ResponseFormat(
    val type: String // e.g. "application/json"
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

// --- Retrofit & OkHttp Service Declaration ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiApiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val service: GeminiApiService = retrofit.create(GeminiApiService::class.java)

    /**
     * Parse raw Gemini AI Response text, strip markdown formatting if any,
     * and convert the JSON response to a structured scene breakdown.
     */
    fun parseScriptResponse(rawJsonText: String): GeminiScriptResponse? {
        val cleaned = cleanJsonText(rawJsonText)
        return try {
            val adapter = moshi.adapter(GeminiScriptResponse::class.java)
            adapter.fromJson(cleaned)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun cleanJsonText(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```json")) {
            text = text.substring(7)
        } else if (text.startsWith("```")) {
            text = text.substring(3)
        }
        if (text.endsWith("```")) {
            text = text.substring(0, text.length - 3)
        }
        return text.trim()
    }

    /**
     * Builds standard prompts to send to Gemini API for analyzing the script.
     */
    fun buildSystemInstruction(): String {
        return """
            You are a Hollywood-grade visual animator director and professional voice modulation actor.
            Your task is to analyze user-provided scripts (written in either Bangla or English) and convert them into a structured, sentence-by-sentence cinematic animation timeline.
            
            You MUST break the script down strictly into sequential audio-visual scenes where the voice matches the emotional frequency, and the animation illustrates the dynamic scene context.
            
            Format your final response strictly as a single JSON object. Do not include standard conversational prefaces, warnings, or external commentary.
            
            Strict structural requirement for output JSON:
            {
               "scenes": [
                  {
                     "text": "Exact text sentence to be spoken by Text-To-Speech. Keep translations accurate to the input script. Do not change the original meanings.",
                     "emotion": "Select one suitable vocal emotion: 'excited', 'happy', 'sad', 'dramatic', 'serious', 'whispering', 'suspenseful', 'energetic'",
                     "visualTitle": "Short 2 to 4 word thematic title for the scene (in English or Bangla relevant to language of the text)",
                     "themeStyle": "Select one background canvas ambient style: 'space' (cosmic purple, stars, high tech glowing), 'nature' (green hills, clean clouds, wind), 'nature_dark' (mysterious woods, dark blue moonlight, stars), 'tech' (neon blue, gridlines, cyber circuits), 'history' (royal crimson, columns, visual monument), 'abstract' (flowing energy circles, gradient pulses)",
                     "avatarExpression": "Select character state: 'talking_happy', 'talking_sad', 'talking_excited', 'talking_serious', 'talking_mysterious'",
                     "pitch": 1.0, // Floating value from 0.8 to 1.25. (e.g. serious/dramatic -> 0.85, excited/energetic -> 1.15, whispering -> 0.9)
                     "speed": 1.0  // Floating speech speed from 0.8 to 1.25. (e.g. whispering/sad -> 0.85, excited/energetic -> 1.15)
                  }
               ]
            }
        """.trimIndent()
    }
}
