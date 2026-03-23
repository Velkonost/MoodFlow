package com.moodflow.data.db

/**
 * Модель для результата SQL-агрегации количества сессий по эмоциям.
 *
 * Используется в запросе [EmotionSessionDao.getEmotionCounts] для получения
 * статистики — сколько раз каждая эмоция была выбрана.
 *
 * @property emotion Строковое имя эмоции (соответствует [com.moodflow.data.model.Emotion.name]).
 * @property count Количество сессий с данной эмоцией.
 */
data class EmotionCount(
    val emotion: String,
    val count: Int
)
