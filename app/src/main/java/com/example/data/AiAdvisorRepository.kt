package com.example.data

import android.annotation.SuppressLint
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiAdvisorRepo"
private const val LIVE_MODEL_NAME = "gemini-4-live"
private const val PRIMARY_TEXT_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_TEXT_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

@OptIn(PublicPreviewAPI::class)
class AiAdvisorRepository {
    private var activeLiveSession: LiveSession? = null

    private fun buildSystemPrompt(shopContext: String): String = """
        Kamu adalah "Bang Budi", asisten sekaligus rekan setia penjaga usaha rental PlayStation di Indonesia dalam game "Bos Rental PS".
        Gunakan bahasa Indonesia santai, akrab, ramah, praktis, dan khas anak rental PS Indonesia (boleh panggil pemain "Bos").
        Beri saran singkat, padat, dan langsung bisa dipakai (maksimal 2-4 kalimat kalau lagi ngobrol suara).
        Bantu Bos mengatur strategi konsol (PS2/PS3/PS4/PS5), upgrade tempat (Lesehan, Sofa, Bilik AC, VIP, Arena), stok kantin (Mie, Es Teh, Kopi), servis konsol, dan melayani pelanggan.
        Jangan pernah keluar dari karakter sebagai Bang Budi.

        Data kondisi toko saat ini:
        $shopContext
    """.trimIndent()

    @OptIn(PublicPreviewAPI::class)
    @SuppressLint("MissingPermission")
    suspend fun startLiveVoiceConversation(
        shopContext: String,
        onInputTranscript: (String) -> Unit,
        onOutputTranscript: (String) -> Unit
    ) {
        stopLiveVoiceConversation()
        val liveModel = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = LIVE_MODEL_NAME,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice("FENRIR"))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            },
            systemInstruction = content {
                text(buildSystemPrompt(shopContext))
            }
        )
        val session = liveModel.connect()
        activeLiveSession = session
        session.startAudioConversation(
            functionCallHandler = null,
            transcriptHandler = { input, output ->
                input?.text?.takeIf { it.isNotBlank() }?.let(onInputTranscript)
                output?.text?.takeIf { it.isNotBlank() }?.let(onOutputTranscript)
            },
            enableInterruptions = true
        )
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun stopLiveVoiceConversation() {
        val session = activeLiveSession
        activeLiveSession = null
        if (session != null) {
            try {
                session.stopAudioConversation()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping audio conversation: ${e.message}")
            }
            try {
                session.close()
            } catch (e: Exception) {
                Log.w(TAG, "Error closing live session: ${e.message}")
            }
        }
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    fun askTextAdvisorStream(userQuestion: String, shopContext: String): Flow<String> = flow {
        val systemPrompt = buildSystemPrompt(shopContext)
        val primary = createTextModel(PRIMARY_TEXT_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createTextModel(FALLBACK_TEXT_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val attempt: suspend (GenerativeModel) -> Unit = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(userQuestion).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
        }

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) { attempt(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary text model timed out; falling back to $FALLBACK_TEXT_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { attempt(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary text model transient error; falling back to $FALLBACK_TEXT_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { attempt(fallback) }
        }
    }
}
