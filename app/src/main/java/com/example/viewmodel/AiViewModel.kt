package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DishImageSize
import com.example.data.GeetaAiRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AiViewModel"

data class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val streaming: Boolean = false
)

sealed interface TextAiState {
    data object Idle : TextAiState
    data object Loading : TextAiState
    data class Streaming(val text: String) : TextAiState
    data class Success(val text: String) : TextAiState
    data class Error(val message: String) : TextAiState
}

sealed interface DishPhotoGenState {
    data object Idle : DishPhotoGenState
    data class Loading(val sizeLabel: String) : DishPhotoGenState
    data class Success(val dishId: String, val bitmap: Bitmap, val sizeLabel: String) : DishPhotoGenState
    data class Error(val message: String) : DishPhotoGenState
}

class AiViewModel(
    private val aiRepository: GeetaAiRepository
) : ViewModel() {

    private val chatHistory = mutableListOf<Content>()
    private var nextMessageId = 2L

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = 1L,
                fromUser = false,
                text = "Namaste! I am your Geeta Restaurant dining host. Tell me your mood, spice level, or Jain preference and I will suggest the best pure-veg North & South Indian dishes!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _advisorState = MutableStateFlow<TextAiState>(TextAiState.Idle)
    val advisorState: StateFlow<TextAiState> = _advisorState.asStateFlow()

    private val _locationInfoState = MutableStateFlow<TextAiState>(TextAiState.Idle)
    val locationInfoState: StateFlow<TextAiState> = _locationInfoState.asStateFlow()

    private val _photoGenState = MutableStateFlow<DishPhotoGenState>(DishPhotoGenState.Idle)
    val photoGenState: StateFlow<DishPhotoGenState> = _photoGenState.asStateFlow()

    private val _generatedDishPhotos = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val generatedDishPhotos: StateFlow<Map<String, Bitmap>> = _generatedDishPhotos.asStateFlow()

    fun sendWaiterMessage(rawPrompt: String) {
        val message = rawPrompt.trim()
        if (message.isEmpty() || _isChatSending.value) return
        _chatError.value = null
        _isChatSending.value = true

        val userMsgId = nextMessageId++
        val botMsgId = nextMessageId++
        _chatMessages.update {
            it + ChatMessage(id = userMsgId, fromUser = true, text = message) +
                ChatMessage(id = botMsgId, fromUser = false, text = "", streaming = true)
        }

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamWaiterReply(
                    history = chatHistory.toList(),
                    userMessage = message
                ) { partial ->
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == botMsgId) msg.copy(text = partial, streaming = true) else msg
                        }
                    }
                }
                if (reply.isBlank()) {
                    _chatMessages.update { list -> list.filterNot { it.id == botMsgId } }
                    _chatError.value = "The waiter returned an empty reply. Please ask again."
                } else {
                    chatHistory.add(content("user") { text(message) })
                    chatHistory.add(content("model") { text(reply) })
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == botMsgId) msg.copy(text = reply, streaming = false) else msg
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Waiter chat timed out", e)
                _chatMessages.update { list -> list.filterNot { it.id == botMsgId } }
                _chatError.value = "The waiter took too long to respond. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Waiter chat failed", e)
                _chatMessages.update { list -> list.filterNot { it.id == botMsgId } }
                _chatError.value = e.localizedMessage ?: "Failed to get recommendation."
            } finally {
                _isChatSending.value = false
            }
        }
    }

    fun askDeepDietaryAdvisor(
        dinersCount: Int,
        budgetInr: String,
        dietaryFocus: String,
        extraNotes: String
    ) {
        val prompt = buildString {
            appendLine("Plan a balanced pure-veg feast at Geeta Restaurant.")
            appendLine("Number of diners: $dinersCount")
            appendLine("Target budget (INR): ${budgetInr.ifBlank { "Flexible" }}")
            appendLine("Dietary focus / restrictions: ${dietaryFocus.ifBlank { "Balanced North + South Indian" }}")
            if (extraNotes.isNotBlank()) appendLine("Extra preferences: $extraNotes")
            appendLine("Recommend specific combos combining our South Indian and North Indian dishes, explain nutrition & Jain/allergen adaptations, and estimate total INR cost.")
        }
        viewModelScope.launch {
            _advisorState.value = TextAiState.Loading
            try {
                var finalResult = ""
                aiRepository.streamDietaryAdvice(prompt).collect { partial ->
                    finalResult = partial
                    _advisorState.value = TextAiState.Streaming(partial)
                }
                _advisorState.value = if (finalResult.isNotBlank()) {
                    TextAiState.Success(finalResult)
                } else {
                    TextAiState.Error("Advisor returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Deep advisor timed out", e)
                _advisorState.value = TextAiState.Error("Deep reasoning timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deep advisor failed", e)
                _advisorState.value = TextAiState.Error(e.localizedMessage ?: "Unable to compute dietary plan.")
            }
        }
    }

    fun searchRestaurantLocationInfo(cityOrQuery: String) {
        val cleanQuery = cityOrQuery.trim().ifEmpty { "Geeta Restaurant pure veg Surat Vadodara locations hours menu" }
        val prompt = "Find up-to-date details about: $cleanQuery. Summarize exact pure-veg North & South Indian offerings, likely opening hours, and helpful dining tips."
        viewModelScope.launch {
            _locationInfoState.value = TextAiState.Loading
            try {
                var finalResult = ""
                aiRepository.streamLocationInfo(prompt).collect { partial ->
                    finalResult = partial
                    _locationInfoState.value = TextAiState.Streaming(partial)
                }
                _locationInfoState.value = if (finalResult.isNotBlank()) {
                    TextAiState.Success(finalResult)
                } else {
                    TextAiState.Error("No restaurant location details found.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Location search timed out", e)
                _locationInfoState.value = TextAiState.Error("Live search timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Location search failed", e)
                _locationInfoState.value = TextAiState.Error(e.localizedMessage ?: "Location lookup failed.")
            }
        }
    }

    fun generateDishPhoto(dishId: String, dishName: String, customPrompt: String, size: DishImageSize) {
        val finalPrompt = customPrompt.trim().ifEmpty {
            "$dishName served fresh at Geeta Restaurant, garnished beautifully"
        }
        viewModelScope.launch {
            _photoGenState.value = DishPhotoGenState.Loading(size.label)
            try {
                val bitmap = aiRepository.generateDishPhoto(finalPrompt, size)
                _photoGenState.value = DishPhotoGenState.Success(dishId, bitmap, size.label)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Dish photo generation timed out", e)
                _photoGenState.value = DishPhotoGenState.Error("Image generation timed out after 60 seconds. Please try 1K or retry.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Dish photo quota exceeded", e)
                _photoGenState.value = DishPhotoGenState.Error("Image generation quota exceeded. Verify Firebase Blaze billing & quota.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dish photo generation failed", e)
                _photoGenState.value = DishPhotoGenState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun applyGeneratedPhotoToDish(dishId: String, bitmap: Bitmap) {
        _generatedDishPhotos.update { it + (dishId to bitmap) }
    }

    fun resetPhotoGenState() {
        _photoGenState.value = DishPhotoGenState.Idle
    }

    companion object {
        fun provideFactory(aiRepository: GeetaAiRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { AiViewModel(aiRepository) }
            }
    }
}
