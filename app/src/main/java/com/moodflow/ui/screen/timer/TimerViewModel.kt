package com.moodflow.ui.screen.timer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodflow.data.model.Emotion
import com.moodflow.data.model.EmotionSession
import com.moodflow.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel экрана таймера.
 *
 * Управляет жизненным циклом секундомера: запуск, остановка, сохранение сессии.
 * Тип эмоции извлекается из аргумента навигации "emotion" через [SavedStateHandle].
 *
 * Таймер обновляется каждые 50мс для плавного отображения времени.
 * После остановки показывает диалог для ввода заметки, затем сохраняет
 * сессию в базу через [SessionRepository].
 */
@HiltViewModel
class TimerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SessionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TimerState())
    /** Публичное состояние для подписки из UI. */
    val state = _state.asStateFlow()

    /** Корутина таймера — отменяется при остановке. */
    private var timerJob: Job? = null

    init {
        // Извлекаем тип эмоции из навигационного аргумента
        val emotionName = savedStateHandle.get<String>("emotion") ?: "CALM"
        _state.value = _state.value.copy(emotion = Emotion.valueOf(emotionName))
        startTimer()
    }

    /** Запускает корутину секундомера с интервалом обновления 50мс. */
    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (_state.value.isRunning) {
                delay(50)
                _state.value = _state.value.copy(elapsedMs = _state.value.elapsedMs + 50)
            }
        }
    }

    /** Останавливает таймер и показывает диалог ввода заметки. */
    fun stopTimer() {
        _state.value = _state.value.copy(isRunning = false, isStopped = true, showNoteDialog = true)
        timerJob?.cancel()
    }

    /**
     * Сохраняет сессию в базу данных с указанной заметкой.
     * После сохранения устанавливает флаг [TimerState.saved],
     * что вызывает навигацию обратно на главный экран.
     */
    fun saveSession(note: String) {
        viewModelScope.launch {
            repository.saveSession(
                EmotionSession(
                    emotion = _state.value.emotion,
                    durationMs = _state.value.elapsedMs,
                    note = note
                )
            )
            _state.value = _state.value.copy(showNoteDialog = false, saved = true)
        }
    }

    /** Закрывает диалог без заметки — сохраняет сессию с пустой строкой. */
    fun dismissDialog() {
        saveSession("")
    }
}
