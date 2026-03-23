package com.moodflow.data.db

import androidx.room.TypeConverter
import com.moodflow.data.model.Emotion

/**
 * Конвертеры типов для Room.
 *
 * Room не умеет хранить enum-типы напрямую — этот класс обеспечивает
 * сериализацию [Emotion] в строку (имя enum-значения) и обратно.
 */
internal class Converters {

    /** Преобразует [Emotion] в строку для сохранения в БД. */
    @TypeConverter
    fun fromEmotion(emotion: Emotion): String = emotion.name

    /** Восстанавливает [Emotion] из строки при чтении из БД. */
    @TypeConverter
    fun toEmotion(name: String): Emotion = Emotion.valueOf(name)
}
