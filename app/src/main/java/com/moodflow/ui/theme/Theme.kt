package com.moodflow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Тёмная цветовая схема приложения.
 *
 * Основана на Material 3 Dark Theme с фиолетовым акцентом (#BB86FC).
 * Тёмный фон (#121212) обеспечивает контрастность для ярких цветов эмоций
 * и создаёт атмосферу для анимированных фонов на экране таймера.
 */
private val DarkColors = darkColorScheme(
    primary = Color(0xFFBB86FC),       // Фиолетовый акцент (навигация, кнопки)
    secondary = Color(0xFF03DAC6),     // Бирюзовый вторичный акцент
    background = Color(0xFF121212),    // Основной фон приложения
    surface = Color(0xFF1E1E1E),       // Фон карточек и диалогов
    surfaceVariant = Color(0xFF2A2A2A),// Фон вариантов поверхности
    onBackground = Color.White,        // Текст на фоне
    onSurface = Color.White,           // Текст на поверхности
    onSurfaceVariant = Color(0xFFB0B0B0), // Второстепенный текст
    outline = Color(0xFF444444)        // Границы и разделители
)

/**
 * Корневая тема приложения MoodFlow.
 *
 * Оборачивает всё содержимое в Material 3 тему с тёмной цветовой схемой.
 * Используется в [com.moodflow.MainActivity] как единственная тема.
 */
@Composable
fun MoodFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
