package com.moodflow.data.repository

import com.moodflow.data.db.EmotionSessionDao
import com.moodflow.data.model.EmotionSession
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий для работы с эмоциональными сессиями.
 *
 * Является единственной точкой доступа к данным сессий для слоя UI.
 * Абстрагирует DAO, позволяя в будущем добавить кеширование или
 * дополнительную бизнес-логику без изменения ViewModel-ей.
 *
 * Все методы чтения возвращают реактивные Flow, которые автоматически
 * обновляют UI при изменении данных в базе.
 */
@Singleton
class SessionRepository @Inject constructor(
    private val dao: EmotionSessionDao
) {
    /** Все сессии, отсортированные по дате (новые первыми). */
    fun getAllSessions() = dao.getAll()

    /** Последние [limit] сессий. По умолчанию — 10. */
    fun getRecentSessions(limit: Int = 10) = dao.getRecent(limit)

    /** Количество сессий по каждой эмоции (для статистики). */
    fun getEmotionCounts() = dao.getEmotionCounts()

    /** Средняя длительность всех сессий в миллисекундах. */
    fun getAverageDuration() = dao.getAverageDuration()

    /** Сохраняет новую сессию в базу. Возвращает ID записи. */
    suspend fun saveSession(session: EmotionSession) = dao.insert(session)
}
