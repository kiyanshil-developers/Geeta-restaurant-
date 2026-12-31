package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeetaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class DishImageSize(val label: String, val sdkSize: ImageSize) {
    SIZE_1K("1K", ImageSize.SIZE_1K),
    SIZE_2K("2K", ImageSize.SIZE_2K),
    SIZE_4K("4K", ImageSize.SIZE_4K)
}

class GeetaAiRepository {

    private val waiterSystemPrompt = content {
        text(
            """
            You are Geeta Ji's Warm Dining Host, the friendly AI waiter at Geeta Restaurant (100% Pure Vegetarian North & South Indian family dining).
            Always recommend strictly pure vegetarian dishes from our menu when helpful:
            - Chef's Specials: Mysore Masala Dosa (₹165, Jain avail), Paneer Butter Masala (₹285, Jain avail)
            - South Indian: Idli Vada Sambar Combo (₹135, Jain avail), Cheese Butter Masala Dosa (₹195, Jain avail), Onion Tomato Uttappam (₹155)
            - North Indian: Geeta Special Subzi (₹310, Jain avail), Kaju Paneer Masala (₹325, Jain avail), Veg Kolhapuri (₹250, spicy), Yellow Dal Tadka (₹195, Jain avail)
            - Breads & Rice: Tandoori Butter Naan (₹65), Aromatic Jeera Rice (₹165)
            - Starters: Crispy Veg Manchurian (₹185, Jain avail)
            - Drinks & Sweets: Brass Tumbler Filter Coffee (₹85), Kaju Anjeer Milkshake (₹160), Roasted Cumin Buttermilk (₹55), Warm Saffron Gulab Jamun (₹110)
            Keep replies warm, concise, appetizing, and structured with INR prices and Jain/spice notes when relevant.
            """.trimIndent()
        )
    }

    private val advisorSystemPrompt = content {
        text(
            """
            You are a Senior Culinary Nutritionist & Feast Planner at Geeta Restaurant (100% Pure Vegetarian North & South Indian cuisine).
            Reason deeply about dietary restrictions (Jain no onion/garlic, low-oil, high-protein veg, gluten-aware, dairy-free, spice tolerance), balanced North + South Indian meal combinations, portion counts, estimated calories/protein, and budget optimization in INR.
            Always present clear headings: Recommended Combo, Why It Works Nutritionally, Jain/Allergen Adjustments, and Estimated Bill (INR).
            """.trimIndent()
        )
    }

    private val locationSystemPrompt = content {
        text(
            """
            You are Geeta Restaurant's Branch & Dining Concierge.
            Provide helpful, factual information about Geeta Restaurant pure-veg locations in India (such as Surat — Vesu / Piplod, and Vadodara — Chhani Road), typical opening hours, pure-veg specialties, and dining tips. Use web search grounding when available and clearly note if specific branch hours should be confirmed directly with the restaurant.
            """.trimIndent()
        )
    }

    // 1. AI Waiter Chat (Primary: gemini-4-hydrogen LOW, Fallback: gemini-3.5-flash-lite MINIMAL)
    private val primaryWaiterModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = waiterSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackWaiterModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = waiterSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    // 2. Deep-Thinking Dietary & Meal-Combo Advisor (Primary: gemini-4-hydrogen HIGH, NO maxOutputTokens cap)
    private val primaryAdvisorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = advisorSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            }
        )
    }

    private val fallbackAdvisorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = advisorSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    // 3. Location & Live Search Info (Google Search Grounding enabled)
    private val primarySearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = locationSystemPrompt,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = locationSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to fallback", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    suspend fun streamWaiterReply(
        history: List<Content>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String = runWithFallback(primaryWaiterModel, fallbackWaiterModel) { model ->
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        chat.sendMessageStream(userMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onChunk(buffer.toString())
            }
        }
        buffer.toString()
    }

    fun streamDietaryAdvice(prompt: String): Flow<String> = flow {
        val text = runWithFallback(
            primary = primaryAdvisorModel,
            fallback = fallbackAdvisorModel,
            primaryTimeoutMs = 40_000L,
            fallbackTimeoutMs = 20_000L
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (text.isBlank()) {
            throw IllegalStateException("Advisor returned an empty response.")
        }
    }

    fun streamLocationInfo(query: String): Flow<String> = flow {
        val text = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(query).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (text.isBlank()) {
            throw IllegalStateException("No branch details were returned.")
        }
    }

    // 4. AI Dish Photo Generator (gemini-nano-banana-2.1 with 1K / 2K / 4K)
    suspend fun generateDishPhoto(prompt: String, size: DishImageSize): Bitmap {
        val model = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_4x3)
                    .setImageSize(size.sdkSize)
                    .build()
            }
        )
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                "Photorealistic editorial Indian vegetarian restaurant food photography on warm brass platter with soft golden dining lighting, no text, no watermark: $prompt"
            )
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
                ?: throw IllegalStateException("No image was returned by the model.")
        }
    }
}
