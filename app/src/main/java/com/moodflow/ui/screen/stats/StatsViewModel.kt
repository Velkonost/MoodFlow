package com.moodflow.ui.screen.stats

import androidx.lifecycle.ViewModel
import com.moodflow.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * ViewModel экрана сводки (статистики).
 *
 * Предоставляет три реактивных потока данных:
 * - количество сессий по каждой эмоции (для горизонтальных полос);
 * - средняя длительность всех сессий;
 * - последние 5 сессий (для быстрого обзора).
 */
@HiltViewModel
class StatsViewModel @Inject constructor(repository: SessionRepository) : ViewModel() {
    /** Количество сессий, сгруппированное по типу эмоции. */
    val emotionCounts = repository.getEmotionCounts()

    /** Средняя длительность всех сессий (null, если сессий нет). */
    val averageDuration = repository.getAverageDuration()

    /** Последние 5 сессий для блока «Последние сессии». */
    val recentSessions = repository.getRecentSessions(5)
}
