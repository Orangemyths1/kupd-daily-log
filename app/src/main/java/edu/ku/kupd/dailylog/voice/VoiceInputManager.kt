package edu.ku.kupd.dailylog.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceUiState(
    val isListening: Boolean = false,
    val activeField: VoiceFieldId? = null,
    val partialText: String = "",
    val autoAdvanceEnabled: Boolean = true,
    val statusMessage: String? = null
)

class VoiceInputManager(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var onResultCallback: ((VoiceFieldId, String) -> Unit)? = null
    private var onFallbackIntentCallback: ((VoiceFieldId, Intent) -> Unit)? = null

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    fun setAutoAdvance(enabled: Boolean) {
        _state.value = _state.value.copy(autoAdvanceEnabled = enabled)
    }

    fun startListening(
        fieldId: VoiceFieldId,
        promptLabel: String,
        onResult: (VoiceFieldId, String) -> Unit,
        onFallbackIntent: (VoiceFieldId, Intent) -> Unit
    ) {
        mainHandler.post {
            onResultCallback = onResult
            onFallbackIntentCallback = onFallbackIntent

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                launchIntentFallback(fieldId, promptLabel)
                return@post
            }

            destroyRecognizer()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        activeField = fieldId,
                        partialText = "",
                        statusMessage = "Listening for $promptLabel..."
                    )
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val active = _state.value.activeField
                    _state.value = _state.value.copy(
                        isListening = false,
                        partialText = "",
                        statusMessage = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap mic to retry."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                            else -> "Voice input unavailable ($error). Opening system voice..."
                        }
                    )
                    if (error != SpeechRecognizer.ERROR_NO_MATCH &&
                        error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT &&
                        error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS &&
                        active != null
                    ) {
                        launchIntentFallback(active, promptLabel)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    val field = _state.value.activeField ?: fieldId
                    _state.value = _state.value.copy(
                        isListening = false,
                        partialText = "",
                        statusMessage = null
                    )
                    if (text.isNotBlank()) {
                        onResultCallback?.invoke(field, text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _state.value = _state.value.copy(partialText = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak $promptLabel")
            }

            _state.value = _state.value.copy(
                isListening = true,
                activeField = fieldId,
                partialText = "",
                statusMessage = "Listening for $promptLabel..."
            )
            runCatching {
                recognizer.startListening(intent)
            }.onFailure {
                launchIntentFallback(fieldId, promptLabel)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            destroyRecognizer()
            _state.value = _state.value.copy(
                isListening = false,
                activeField = null,
                partialText = "",
                statusMessage = null
            )
        }
    }

    fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    private fun launchIntentFallback(fieldId: VoiceFieldId, promptLabel: String) {
        _state.value = _state.value.copy(
            isListening = false,
            activeField = fieldId,
            partialText = "",
            statusMessage = null
        )
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak $promptLabel")
        }
        onFallbackIntentCallback?.invoke(fieldId, intent)
    }

    private fun destroyRecognizer() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }
}
