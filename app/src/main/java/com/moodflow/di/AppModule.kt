package com.moodflow.di

import android.content.Context
import androidx.room.Room
import com.moodflow.data.db.EmotionSessionDao
import com.moodflow.data.db.MoodFlowDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt-модуль для внедрения зависимостей уровня приложения.
 *
 * Предоставляет синглтон базы данных Room и DAO для работы с сессиями.
 * Устанавливается в [SingletonComponent], т.к. база данных должна
 * существовать в единственном экземпляре на протяжении всей жизни приложения.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Создаёт и предоставляет экземпляр базы данных Room.
     * Файл базы: `moodflow.db` во внутреннем хранилище приложения.
     */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MoodFlowDatabase =
        Room.databaseBuilder(context, MoodFlowDatabase::class.java, "moodflow.db").build()

    /** Извлекает DAO из базы данных для инъекции в репозиторий. */
    @Provides
    fun provideSessionDao(db: MoodFlowDatabase): EmotionSessionDao = db.sessionDao()
}
