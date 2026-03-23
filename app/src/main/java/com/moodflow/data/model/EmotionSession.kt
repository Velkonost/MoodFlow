package com.moodflow.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Сущность сессии эмоционального таймера.
 *
 * Хранится в таблице `emotion_sessions` локальной базы данных Room.
 * Создаётся после завершения каждой сессии таймера.
 *
 * @property id Уникальный идентификатор (автоинкремент).
 * @property emotion Тип эмоции, выбранной пользователем.
 * @property durationMs Длительность сессии в миллисекундах.
 * @property note Текстовая заметка пользователя (может быть пустой).
 * @property timestamp Unix-время создания записи (миллисекунды с эпохи).
 */
@Entity(tableName = "emotion_sessions")
data class EmotionSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val emotion: Emotion,
    val durationMs: Long,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
