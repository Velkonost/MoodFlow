package com.moodflow.ui.screen.diary

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodflow.data.model.EmotionSession
import java.text.SimpleDateFormat
import java.util.*

/**
 * Экран дневника эмоциональных сессий.
 *
 * Отображает хронологический список всех завершённых сессий (новые сверху).
 * Каждая сессия представлена карточкой с эмодзи, названием эмоции,
 * длительностью, заметкой (если есть) и датой/временем.
 *
 * Список обновляется реактивно при добавлении новых сессий.
 * Используется `animateItem()` для плавной анимации перестановки элементов.
 */
@Composable
fun DiaryScreen(viewModel: DiaryViewModel = hiltViewModel()) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle(emptyList())

    // Анимация появления экрана
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(400))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text(
                "Дневник",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (sessions.isEmpty()) {
                // Заглушка для пустого состояния
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Пока пусто", fontSize = 16.sp, color = Color(0xFF666666))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(sessions, key = { _, s -> s.id }) { _, session ->
                        // animateItem() — плавная анимация при изменении порядка/удалении
                        SessionCard(session, Modifier.animateItem())
                    }
                }
            }
        }
    }
}

/**
 * Карточка одной эмоциональной сессии в дневнике.
 *
 * Структура:
 * - Слева: квадратный индикатор с эмодзи эмоции
 * - Справа сверху: название эмоции (цветное) + длительность
 * - Справа (опционально): текст заметки (макс. 2 строки)
 * - Справа снизу: дата и время в формате "dd MMM, HH:mm"
 *
 * @param session Данные сессии для отображения.
 * @param modifier Модификатор (используется для animateItem).
 */
@Composable
private fun SessionCard(session: EmotionSession, modifier: Modifier = Modifier) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("ru")) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Индикатор эмоции — квадрат со скруглёнными углами
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(session.emotion.color.copy(alpha = 0.15f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(session.emotion.emoji, fontSize = 26.sp)
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Название эмоции и длительность в одной строке
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        session.emotion.label,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = session.emotion.color
                    )
                    Text(
                        formatDuration(session.durationMs),
                        fontSize = 14.sp,
                        color = Color(0xFF999999)
                    )
                }

                // Заметка пользователя (если есть)
                if (session.note.isNotBlank()) {
                    Text(
                        session.note,
                        fontSize = 14.sp,
                        color = Color(0xFFB0B0B0),
                        modifier = Modifier.padding(top = 4.dp),
                        maxLines = 2
                    )
                }

                // Дата и время сессии
                Text(
                    dateFormat.format(Date(session.timestamp)),
                    fontSize = 12.sp,
                    color = Color(0xFF666666),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

/** Форматирует длительность из миллисекунд в строку "Xм Yс". */
private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "${minutes}м ${seconds}с"
}
