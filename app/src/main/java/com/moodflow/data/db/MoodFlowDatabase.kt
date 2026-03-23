package com.moodflow.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.moodflow.data.model.EmotionSession

/**
 * Основная база данных приложения MoodFlow.
 *
 * Содержит единственную таблицу [EmotionSession] для хранения
 * истории эмоциональных сессий. Версия 1, без экспорта схемы.
 *
 * Файл базы: `moodflow.db` (создаётся через [com.moodflow.di.AppModule]).
 */
@Database(entities = [EmotionSession::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class MoodFlowDatabase : RoomDatabase() {

    /** Предоставляет доступ к DAO для работы с сессиями. */
    abstract fun sessionDao(): EmotionSessionDao
}
