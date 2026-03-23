package com.moodflow.ui.screen.timer

import com.moodflow.data.model.Emotion

/**
 * Неизменяемое состояние экрана таймера.
 *
 * Используется в [TimerViewModel] через StateFlow для реактивного
 * обновления UI. Каждое изменение создаёт новый экземпляр через `copy()`.
 *
 * @property emotion Текущая эмоция сессии (определяет визуальное оформление).
 * @property elapsedMs Прошедшее время с начала сессии в миллисекундах.
 * @property isRunning Флаг: таймер сейчас работает.
 * @property isStopped Флаг: таймер был остановлен пользователем.
 * @property showNoteDialog Флаг: показывать диалог ввода заметки.
 * @property saved Флаг: сессия сохранена в БД, можно покидать экран.
 */
data class TimerState(
    val emotion: Emotion = Emotion.CALM,
    val elapsedMs: Long = 0,
    val isRunning: Boolean = true,
    val isStopped: Boolean = false,
    val showNoteDialog: Boolean = false,
    val saved: Boolean = false
)
