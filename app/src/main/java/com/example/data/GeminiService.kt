package com.example.data

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    val apiService: GeminiApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GeminiApi::class.java)
    }

    suspend fun getAIResponse(prompt: String, systemPrompt: String? = null): String {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            return "Note: Gemini AI companion is running in offline rule-based advisor mode. To experience live neural insights, please update the GEMINI_API_KEY in the AI Studio Secrets panel."
        }
        
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            ),
            systemInstruction = systemPrompt?.let {
                GeminiContent(parts = listOf(GeminiPart(text = it)))
            }
        )

        return try {
            val response = apiService.generateContent(key, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "I couldn't identify a clear pattern. Please try logging more symptoms!"
        } catch (e: Exception) {
            "Offline AI Advisor: ${getOfflineEmergencyAdvice(prompt)}"
        }
    }

    private fun getOfflineEmergencyAdvice(prompt: String): String {
        val lower = prompt.lowercase()
        return when {
            lower.contains("cramp") || lower.contains("pain") -> {
                "For severe cramps, try applying a warm heating pad to your lower abdomen and sipping hot chamomile or ginger tea. Gentle stretches or light yoga like child's pose can significantly release uterine tension. If pain is unbearable, consider checking in with your doctor."
            }
            lower.contains("mood") || lower.contains("cry") || lower.contains("sad") || lower.contains("emotional") -> {
                "Hormonal transitions during the late luteal phase drastically alter neurotransmitters. Allow yourself to rest, practice abdominal box-breathing, and prioritize self-care today. You're not alone, and this state is temporary as progesterone levels reset."
            }
            lower.contains("irregular") || lower.contains("late") || lower.contains("delay") -> {
                "Cycles can vary due to heavy stress, sleep deficits, changes in activity, or travel. Tracking continuously for 3 consecutive months helps establish your personal standard variance. Focus on clean sleep and hydration today!"
            }
            else -> {
                "Offline Mode: It looks like you logged a symptom or health advice query. Tracking daily habits helps you identify your natural peak triggers. For best safety, save your personalized Health Report PDF/Export and share it on your next clinic visit."
            }
        }
    }
}
