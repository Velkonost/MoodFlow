package com.moodflow.ui.screen.stats

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.moodflow.data.db.EmotionCount
import com.moodflow.data.model.Emotion
import com.moodflow.data.model.EmotionSession

/**
 * Экран сводки (статистики) по эмоциональным сессиям.
 *
 * Содержит:
 * - Два суммарных виджета: общее количество сессий и средняя длительность
 * - Горизонтальные полосы с анимированным заполнением по каждой эмоции
 * - Список последних 5 сессий для быстрого обзора
 *
 * Все данные обновляются реактивно через Flow из [StatsViewModel].
 */
@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val counts by viewModel.emotionCounts.collectAsStateWithLifecycle(emptyList())
    val avgDuration by viewModel.averageDuration.collectAsStateWithLifecycle(null)
    val recent by viewModel.recentSessions.collectAsStateWithLifecycle(emptyList())

    val totalSessions = counts.sumOf { it.count }

    // Анимация появления экрана
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(400))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Заголовок
            item {
                Text(
                    "Сводка",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }

            // Суммарные карточки
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryCard("Сессий", "$totalSessions", Modifier.weight(1f))
                    SummaryCard(
                        "Ср. время",
                        avgDuration?.let { formatDuration(it) } ?: "—",
                        Modifier.weight(1f)
                    )
                }
            }

            // Горизонтальные полосы по эмоциям
            if (counts.isNotEmpty()) {
                item {
                    Text(
                        "По эмоциям",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(counts.sortedByDescending { it.count }) { emotionCount ->
                    EmotionBar(emotionCount, totalSessions)
                }
            }

            // Последние сессии
            if (recent.isNotEmpty()) {
                item {
                    Text(
                        "Последние сессии",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(recent) { session ->
                    RecentRow(session)
                }
            }

            // Заглушка при отсутствии данных
            if (totalSessions == 0) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(top = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Нет данных", fontSize = 16.sp, color = Color(0xFF666666))
                    }
                }
            }
        }
    }
}

/**
 * Суммарная карточка с заголовком и крупным значением.
 *
 * Используется для отображения «Сессий: N» и «Ср. время: Xм Yс».
 */
@Composable
private fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 13.sp, color = Color(0xFF999999))
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

/**
 * Горизонтальная полоса статистики для одной эмоции.
 *
 * Показывает эмодзи, название, количество и цветную полосу,
 * ширина которой пропорциональна доле данной эмоции от общего числа сессий.
 * Заполнение полосы анимировано (800мс, EaseOutCubic).
 *
 * @param emotionCount Данные агрегации (название эмоции + количество).
 * @param total Общее количество сессий (для расчёта доли).
 */
@Composable
private fun EmotionBar(emotionCount: EmotionCount, total: Int) {
    // Безопасное преобразование строки в enum
    val emotion = try {
        Emotion.valueOf(emotionCount.emotion)
    } catch (_: Exception) {
        return
    }
    val targetFraction = if (total > 0) emotionCount.count.toFloat() / total else 0f

    // Анимированное заполнение полосы от 0 до целевого значения
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(800, easing = EaseOutCubic),
        label = "bar_${emotion.name}"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emotion.emoji, fontSize = 22.sp, modifier = Modifier.width(36.dp))
        Column(modifier = Modifier.weight(1f)) {
            // Название и количество
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(emotion.label, fontSize = 14.sp, color = Color.White)
                Text("${emotionCount.count}", fontSize = 14.sp, color = Color(0xFF999999))
            }
            Spacer(Modifier.height(4.dp))

            // Полоса: серый фон + цветное заполнение
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(Color(0xFF2A2A2A), RoundedCornerShape(5.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .background(emotion.color, RoundedCornerShape(5.dp))
                )
            }
        }
    }
}

/** Строка последней сессии: эмодзи + название + длительность. */
@Composable
private fun RecentRow(session: EmotionSession) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(session.emotion.emoji, fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Text(session.emotion.label, fontSize = 14.sp, color = session.emotion.color)
        Spacer(Modifier.weight(1f))
        Text(formatDuration(session.durationMs), fontSize = 14.sp, color = Color(0xFF999999))
    }
}

/** Форматирует длительность из миллисекунд в читаемую строку. */
private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (minutes > 0) "${minutes}м ${seconds}с" else "${seconds}с"
}

/** Кубическая кривая замедления для анимации полос. */
private val EaseOutCubic = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
