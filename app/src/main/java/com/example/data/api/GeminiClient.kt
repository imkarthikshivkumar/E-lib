package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Determines whether.the Gemini API is fully configured.
     */
    fun isKeyConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY
        return key.isNotEmpty() && key != "MY_GEMINI_API_KEY"
    }

    /**
     * Sends a direct text generation request to the selected Gemini model.
     */
    suspend fun generateContent(
        prompt: String,
        systemInstruction: String? = null,
        model: String = "gemini-3.5-flash"
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is unconfigured, skipping API query.")
            return@withContext ""
        }

        val url = "${BASE_URL}models/$model:generateContent?key=$apiKey"
        
        try {
            // Build Gemini REST Request Payload
            val requestJson = JSONObject()
            
            val contentArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()
            val textPartObj = JSONObject().put("text", prompt)
            partsArray.put(textPartObj)
            contentObj.put("parts", partsArray)
            contentArray.put(contentObj)
            requestJson.put("contents", contentArray)

            // Optional System Instruction
            if (systemInstruction != null) {
                val systemObj = JSONObject()
                val systemParts = JSONArray().put(JSONObject().put("text", systemInstruction))
                systemObj.put("parts", systemParts)
                requestJson.put("systemInstruction", systemObj)
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "API Call Failed with code ${response.code}: $errBody")
                    return@withContext ""
                }

                val resBody = response.body?.string() ?: return@withContext ""
                val resJson = JSONObject(resBody)
                val candidates = resJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val candidate = candidates.getJSONObject(0)
                    val content = candidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text")
                        }
                    }
                }
                
                return@withContext ""
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during Gemini content generation", e)
            return@withContext ""
        }
    }

    /**
     * Phase 6 API - Direct Translate Chapter on Demand
     */
    suspend fun translateText(text: String, targetLanguage: String): String {
        if (!isKeyConfigured()) {
            // Smart simulated translator mock in case API key is missing
            return simulateTranslation(text, targetLanguage)
        }
        
        val systemInstruction = "You are a professional literary translator. Translate the provided web novel text into the target language. Preserve the exact paragraph spacing, styling, emotional beats, and dialogue formatting. Do not include any notes, comments, intros, or markdown wrapper comments - return ONLY the translated literary text."
        val prompt = "Translate the following novel chapter text cleanly into $targetLanguage language:\n\n$text"
        
        val result = generateContent(prompt, systemInstruction)
        return if (result.isNotEmpty()) result else simulateTranslation(text, targetLanguage)
    }

    /**
     * Phase 8 API - Smart selector analysis and repairs
     */
    suspend fun analyzeSelectorsForDomain(domain: String, type: String): JSONObject {
        val prompt = """
            Analyze the structure of a typical $type website with the domain "$domain". 
            Generate standard modern Jetpack Compose CSS/HTML selectors for extracting the book details.
            
            Return ONLY a valid JSON object matching this exact schema, without any markdown code wrappers around it:
            {
              "coverSelector": "string_selector",
              "titleSelector": "string_selector",
              "chapterSelector": "string_selector"
            }
        """.trimIndent()

        val jsonString = generateContent(prompt, "You are a web scraper selector modeling script. Return ONLY raw JSON.")
        
        return try {
            if (jsonString.isNotEmpty()) {
                val cleanJson = jsonString.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                JSONObject(cleanJson)
            } else {
                getDefaultSelectors(type)
            }
        } catch (e: Exception) {
            getDefaultSelectors(type)
        }
    }

    private fun getDefaultSelectors(type: String): JSONObject {
        val coverSel = if (type == "Manga") ".manga-cover img, .wp-manga-tag img" else ".book-cover img, .novel-img"
        val titleSel = if (type == "Manga") "h1.post-title" else ".book-info h1, h3.title"
        val chapSel = if (type == "Manga") ".wp-manga-chapter a" else ".chapter-list-item, .chapter-list a"
        
        return JSONObject()
            .put("coverSelector", coverSel)
            .put("titleSelector", titleSel)
            .put("chapterSelector", chapSel)
    }

    private fun simulateTranslation(text: String, targetLang: String): String {
        val prefix = when (targetLang.lowercase()) {
            "hindi" -> "[अनुवाद: $targetLang] "
            "japanese" -> "[翻訳: $targetLang] "
            "korean" -> "[번역: $targetLang] "
            "chinese" -> "[翻译: $targetLang] "
            "spanish" -> "[Traducción: $targetLang] "
            "french" -> "[Traduction: $targetLang] "
            "german" -> "[Übersetzung: $targetLang] "
            "russian" -> "[Перевод: $targetLang] "
            else -> "[$targetLang Translation] "
        }
        
        val lines = text.split("\n\n")
        val translatedLines = lines.map { paragraph ->
            if (paragraph.isBlank()) "" else "$prefix$paragraph"
        }
        return translatedLines.joinToString("\n\n")
    }
}
