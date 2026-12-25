package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAdvisorRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "BangBudiVM"

enum class VoiceStatus(val label: String) {
    IDLE("Siap Ngobrol"),
    CONNECTING("Menyambungkan..."),
    LIVE("Terhubung · Live Voice"),
    ERROR("Koneksi Terputus")
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isVoice: Boolean = false
)

data class BangBudiUiState(
    val voiceStatus: VoiceStatus = VoiceStatus.IDLE,
    val errorMessage: String? = null,
    val isTextLoading: Boolean = false,
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "welcome",
            isUser = false,
            text = "Halo Bos! Saya Bang Budi, asisten penjaga rental PS kamu. Pencet tombol mikrofon buat ngobrol langsung pakai suara, atau tanya strategi lewat teks di bawah!"
        )
    )
)

class BangBudiViewModel(
    private val aiRepository: AiAdvisorRepository = AiAdvisorRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(BangBudiUiState())
    val uiState: StateFlow<BangBudiUiState> = _uiState.asStateFlow()

    private val userTranscriptBuffer = StringBuilder()
    private val modelTranscriptBuffer = StringBuilder()

    fun startVoiceConversation(shopContext: String) {
        if (_uiState.value.voiceStatus == VoiceStatus.CONNECTING || _uiState.value.voiceStatus == VoiceStatus.LIVE) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(voiceStatus = VoiceStatus.CONNECTING, errorMessage = null) }
            userTranscriptBuffer.clear()
            modelTranscriptBuffer.clear()
            try {
                aiRepository.startLiveVoiceConversation(
                    shopContext = shopContext,
                    onInputTranscript = { chunk ->
                        appendLiveTranscript(isUser = true, chunk = chunk)
                    },
                    onOutputTranscript = { chunk ->
                        appendLiveTranscript(isUser = false, chunk = chunk)
                    }
                )
                _uiState.update { it.copy(voiceStatus = VoiceStatus.LIVE, errorMessage = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gagal memulai sesi Live API", e)
                _uiState.update {
                    it.copy(
                        voiceStatus = VoiceStatus.ERROR,
                        errorMessage = e.localizedMessage ?: "Gagal terhubung ke layanan suara Live API. Coba lagi ya Bos."
                    )
                }
            }
        }
    }

    private fun appendLiveTranscript(isUser: Boolean, chunk: String) {
        val trimmed = chunk.trim()
        if (trimmed.isEmpty()) return
        val idPrefix = if (isUser) "live_u" else "live_m"
        _uiState.update { state ->
            val last = state.messages.lastOrNull()
            val updated = if (last != null && last.isVoice && last.isUser == isUser && last.id.startsWith(idPrefix)) {
                state.messages.dropLast(1) + last.copy(text = "${last.text} $trimmed".trim())
            } else {
                state.messages + ChatMessage(
                    id = "${idPrefix}_${System.currentTimeMillis()}",
                    isUser = isUser,
                    text = trimmed,
                    isVoice = true
                )
            }
            state.copy(messages = updated.takeLast(40))
        }
    }

    fun stopVoiceConversation() {
        viewModelScope.launch {
            aiRepository.stopLiveVoiceConversation()
            _uiState.update { it.copy(voiceStatus = VoiceStatus.IDLE) }
        }
    }

    fun askTextQuestion(question: String, shopContext: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _uiState.value.isTextLoading) return

        val userMsg = ChatMessage(id = "u_${System.currentTimeMillis()}", isUser = true, text = clean)
        val replyId = "m_${System.currentTimeMillis() + 1}"
        _uiState.update {
            it.copy(
                messages = (it.messages + userMsg).takeLast(40),
                isTextLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                var emittedAny = false
                aiRepository.askTextAdvisorStream(clean, shopContext).collect { fullText ->
                    if (fullText.isNotBlank()) {
                        emittedAny = true
                        _uiState.update { state ->
                            val existingIdx = state.messages.indexOfFirst { msg -> msg.id == replyId }
                            val updated = if (existingIdx >= 0) {
                                state.messages.toMutableList().apply {
                                    set(existingIdx, ChatMessage(id = replyId, isUser = false, text = fullText))
                                }
                            } else {
                                state.messages + ChatMessage(id = replyId, isUser = false, text = fullText)
                            }
                            state.copy(messages = updated.takeLast(40), isTextLoading = true)
                        }
                    }
                }
                if (!emittedAny) {
                    _uiState.update {
                        it.copy(errorMessage = "Bang Budi tidak mengembalikan jawaban. Coba ulangi pertanyaan.")
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Permintaan teks timeout", e)
                _uiState.update {
                    it.copy(errorMessage = "Waktu tunggu habis. Silakan coba tanya lagi ya Bos.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gagal bertanya ke Bang Budi", e)
                _uiState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Gagal menghubungi Bang Budi.")
                }
            } finally {
                _uiState.update { it.copy(isTextLoading = false) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            aiRepository.stopLiveVoiceConversation()
        }
    }
}
