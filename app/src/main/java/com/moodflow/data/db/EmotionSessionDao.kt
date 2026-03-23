package com.moodflow.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.moodflow.data.model.EmotionSession
import kotlinx.coroutines.flow.Flow

/**
 * DAO (Data Access Object) для работы с таблицей эмоциональных сессий.
 *
 * Все методы чтения возвращают [Flow] для реактивного обновления UI
 * при изменении данных в базе.
 */
@Dao
interface EmotionSessionDao {

    /** Вставляет новую сессию в базу. Возвращает ID созданной записи. */
    @Insert
    suspend fun insert(session: EmotionSession): Long

    /** Возвращает все сессии, отсортированные по дате (новые первыми). */
    @Query("SELECT * FROM emotion_sessions ORDER BY timestamp DESC")
    fun getAll(): Flow<List<EmotionSession>>

    /** Возвращает последние [limit] сессий, отсортированные по дате. */
    @Query("SELECT * FROM emotion_sessions ORDER BY timestamp DESC LIMIT :limit")
    fun getRecent(limit: Int): Flow<List<EmotionSession>>

    /** Возвращает количество сессий, сгруппированное по типу эмоции. */
    @Query("SELECT emotion, COUNT(*) as count FROM emotion_sessions GROUP BY emotion")
    fun getEmotionCounts(): Flow<List<EmotionCount>>

    /** Возвращает среднюю длительность всех сессий в миллисекундах. */
    @Query("SELECT AVG(durationMs) FROM emotion_sessions")
    fun getAverageDuration(): Flow<Long?>
}
