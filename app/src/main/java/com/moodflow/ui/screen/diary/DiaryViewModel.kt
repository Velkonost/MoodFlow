package com.moodflow.ui.screen.diary

import androidx.lifecycle.ViewModel
import com.moodflow.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * ViewModel экрана дневника.
 *
 * Предоставляет реактивный поток всех эмоциональных сессий,
 * отсортированных по дате (новые первыми). UI автоматически
 * обновляется при добавлении новых записей в базу.
 */
@HiltViewModel
class DiaryViewModel @Inject constructor(repository: SessionRepository) : ViewModel() {
    /** Все сессии из базы данных как реактивный Flow. */
    val sessions = repository.getAllSessions()
}
