package com.moodflow.ui.screen.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodflow.data.model.Emotion
import kotlin.math.*

/**
 * Главный экран приложения — выбор эмоции.
 *
 * Содержит интерактивное колесо эмоций с 5 узлами и кнопку «Начать».
 * При выборе эмоции узел увеличивается (spring-анимация), линия подсвечивается,
 * название эмоции появляется в центральном круге. Кнопка «Начать» появляется
 * с scale-анимацией только после выбора.
 *
 * @param onStartSession Колбэк, вызываемый при нажатии «Начать» с выбранной эмоцией.
 */
@Composable
fun HomeScreen(onStartSession: (Emotion) -> Unit) {
    var selectedEmotion by remember { mutableStateOf<Emotion?>(null) }

    // Плавная смена цвета кнопки при выборе другой эмоции
    val buttonColor by animateColorAsState(
        targetValue = selectedEmotion?.color ?: Color(0xFF444444),
        animationSpec = tween(400),
        label = "btn"
    )

    // Анимация появления экрана
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    // Пружинная анимация масштаба кнопки
    val buttonScale by animateFloatAsState(
        targetValue = if (selectedEmotion != null) 1f else 0.9f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f),
        label = "bs"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Заголовок с мягкой пульсацией прозрачности
            val titleAlpha by rememberInfiniteTransition(label = "title").animateFloat(
                initialValue = 0.7f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
                label = "ta"
            )
            Text(
                "Что ты чувствуешь?",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White.copy(alpha = titleAlpha)
            )
            Spacer(Modifier.height(40.dp))

            // Колесо эмоций
            EmotionWheel(
                selected = selectedEmotion,
                onSelect = { selectedEmotion = it },
                modifier = Modifier.size(340.dp)
            )

            Spacer(Modifier.height(40.dp))

            // Кнопка «Начать» — появляется только при выбранной эмоции
            AnimatedVisibility(
                visible = selectedEmotion != null,
                enter = fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.8f),
                exit = fadeOut(tween(200))
            ) {
                Button(
                    onClick = { selectedEmotion?.let(onStartSession) },
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(56.dp)
                        .scale(buttonScale),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("Начать", fontSize = 18.sp, color = Color.White)
                }
            }
        }
    }
}

/**
 * Интерактивное колесо эмоций.
 *
 * Рисуется на Canvas с использованием [TextMeasurer] для текста.
 * 5 эмоций расположены равномерно по окружности. Каждый узел
 * представлен кругом с эмодзи внутри. При выборе:
 * - узел увеличивается (spring-анимация);
 * - линия к центру подсвечивается цветом эмоции;
 * - появляется внешнее свечение;
 * - название отображается в центральном круге.
 *
 * Область нажатия каждого узла рассчитывается по расстоянию
 * от точки касания до центра узла (порог: width/5.5).
 *
 * @param selected Текущая выбранная эмоция (null — ничего не выбрано).
 * @param onSelect Колбэк при выборе эмоции.
 * @param modifier Модификатор (размер колеса задаётся через Modifier.size).
 */
@Composable
private fun EmotionWheel(
    selected: Emotion?,
    onSelect: (Emotion) -> Unit,
    modifier: Modifier = Modifier
) {
    val emotions = Emotion.entries
    val textMeasurer = rememberTextMeasurer()

    // Spring-анимация размера каждого узла при выборе/снятии
    val animatedSizes = emotions.map { emotion ->
        animateFloatAsState(
            targetValue = if (emotion == selected) 1.3f else 1f,
            animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
            label = "node_${emotion.name}"
        )
    }

    // Анимация толщины соединительных линий
    val animatedLineWidths = emotions.map { emotion ->
        animateFloatAsState(
            targetValue = if (emotion == selected) 3f else 1.5f,
            animationSpec = tween(300),
            label = "line_${emotion.name}"
        )
    }

    // Анимация прозрачности соединительных линий
    val animatedLineAlphas = emotions.map { emotion ->
        animateFloatAsState(
            targetValue = if (emotion == selected) 0.7f else 0.2f,
            animationSpec = tween(300),
            label = "lalpha_${emotion.name}"
        )
    }

    // Плавная смена цвета центрального круга
    val centerColor by animateColorAsState(
        targetValue = selected?.color?.copy(alpha = 0.2f) ?: Color(0xFF2A2A2A),
        animationSpec = tween(400),
        label = "center"
    )

    // Медленное вращение декоративного внешнего кольца (30 сек на оборот)
    val outerRotation by rememberInfiniteTransition(label = "outer").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(30000, easing = LinearEasing)), label = "or"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { offset ->
                    // Определяем, по какому узлу нажал пользователь
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.width / 2f * 0.68f
                    emotions.forEachIndexed { i, emotion ->
                        val angle = -PI / 2 + 2 * PI * i / emotions.size
                        val x = center.x + radius * cos(angle).toFloat()
                        val y = center.y + radius * sin(angle).toFloat()
                        val dist = sqrt((offset.x - x).pow(2) + (offset.y - y).pow(2))
                        if (dist < size.width / 5.5f) {
                            onSelect(emotion)
                            return@detectTapGestures
                        }
                    }
                }
            }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.width / 2f * 0.68f        // Радиус расположения узлов
            val baseNodeRadius = size.width / 9f          // Базовый радиус узла

            // Декоративное внешнее кольцо
            drawCircle(
                color = selected?.color?.copy(alpha = 0.08f) ?: Color(0xFF222222),
                radius = size.width / 2f * 0.95f,
                center = center,
                style = Stroke(width = 1f)
            )

            // Центральный круг (подсвечивается цветом выбранной эмоции)
            drawCircle(color = centerColor, radius = size.width / 5.5f, center = center)

            // Отрисовка каждого узла эмоции
            emotions.forEachIndexed { i, emotion ->
                // Положение узла на окружности (начало сверху, по часовой)
                val angle = -PI / 2 + 2 * PI * i / emotions.size
                val x = center.x + radius * cos(angle).toFloat()
                val y = center.y + radius * sin(angle).toFloat()
                val isSelected = emotion == selected
                val scale = animatedSizes[i].value
                val nodeRadius = baseNodeRadius * scale

                // Соединительная линия от центра к узлу
                val lineColor = if (isSelected) emotion.color else Color(0xFF555555)
                drawLine(
                    color = lineColor.copy(alpha = animatedLineAlphas[i].value),
                    start = center,
                    end = Offset(x, y),
                    strokeWidth = animatedLineWidths[i].value
                )

                // Внешнее свечение выбранного узла
                if (isSelected) {
                    drawCircle(
                        color = emotion.color.copy(alpha = 0.1f),
                        radius = nodeRadius * 1.3f,
                        center = Offset(x, y)
                    )
                }

                // Заливка узла
                drawCircle(
                    color = if (isSelected) emotion.color.copy(alpha = 0.3f) else Color(0xFF2A2A2A),
                    radius = nodeRadius,
                    center = Offset(x, y)
                )

                // Обводка узла
                drawCircle(
                    color = if (isSelected) emotion.color else Color(0xFF444444),
                    radius = nodeRadius,
                    center = Offset(x, y),
                    style = Stroke(width = if (isSelected) 3f else 1.5f)
                )

                // Эмодзи в центре узла
                val emojiLayout = textMeasurer.measure(
                    AnnotatedString(emotion.emoji),
                    TextStyle(fontSize = if (isSelected) 34.sp else 26.sp)
                )
                drawText(
                    emojiLayout,
                    topLeft = Offset(
                        x - emojiLayout.size.width / 2f,
                        y - emojiLayout.size.height / 2f
                    )
                )
            }

            // Название выбранной эмоции в центральном круге
            if (selected != null) {
                val centerLabel = textMeasurer.measure(
                    AnnotatedString(selected.label),
                    TextStyle(fontSize = 16.sp, color = selected.color)
                )
                drawText(
                    centerLabel,
                    topLeft = Offset(
                        center.x - centerLabel.size.width / 2f,
                        center.y - centerLabel.size.height / 2f
                    )
                )
            }
        }
    }
}
