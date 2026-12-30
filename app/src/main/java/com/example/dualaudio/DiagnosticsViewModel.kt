package com.example.dualaudio

import android.app.Application
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val checks: List<Check> = emptyList(),
    val holdingFocus: Boolean = false,
    val focusLog: List<String> = emptyList()
)

class DiagnosticsViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = CapabilityRepository(app)
    private val audio = app.getSystemService(AudioManager::class.java)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        val name = when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> "Gain"
            AudioManager.AUDIOFOCUS_LOSS -> "Loss"
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> "Transient loss"
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> "Duck"
            else -> "Change $change"
        }
        log(name)
        if (change == AudioManager.AUDIOFOCUS_LOSS) _state.update { it.copy(holdingFocus = false) }
    }

    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
        )
        // Ask to be told about ducking instead of being ducked silently.
        .setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener(listener)
        .build()

    fun refresh() {
        viewModelScope.launch {
            val checks = withContext(Dispatchers.IO) { repository.runChecks() }
            _state.update { it.copy(checks = checks) }
        }
    }

    /** Taking focus will usually pause whatever else is playing. */
    fun toggleFocusTest() {
        if (_state.value.holdingFocus) {
            audio.abandonAudioFocusRequest(request)
            _state.update { it.copy(holdingFocus = false) }
            log("Released")
        } else {
            val granted = audio.requestAudioFocus(request) ==
                AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            _state.update { it.copy(holdingFocus = granted) }
            log(if (granted) "Request granted" else "Request refused")
        }
    }

    fun report(): String = buildString {
        _state.value.checks.forEach { appendLine("[${it.status}] ${it.title}: ${it.detail}") }
        _state.value.focusLog.forEach { appendLine("Focus: $it") }
    }

    private fun log(line: String) =
        _state.update { it.copy(focusLog = (it.focusLog + line).takeLast(10)) }

    override fun onCleared() {
        audio.abandonAudioFocusRequest(request)
    }
}
