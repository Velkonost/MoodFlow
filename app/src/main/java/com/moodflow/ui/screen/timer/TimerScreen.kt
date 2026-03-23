package com.moodflow.ui.screen.timer

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodflow.data.model.Emotion
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Основной экран таймера эмоциональной сессии.
 *
 * Отображает секундомер с уникальными визуальными эффектами для каждой эмоции:
 * - Анимированный фон (пульсация, конфетти, дождь, дыхание)
 * - Эмодзи с пульсирующим масштабом
 * - Цифры времени со свечением
 * - Уникальный элемент управления остановкой
 * - Тактильная обратная связь (вибрация с разной частотой)
 *
 * После остановки показывает диалог для ввода заметки,
 * затем сохраняет сессию в БД и возвращает на главный экран.
 *
 * @param onFinished Колбэк, вызываемый после сохранения сессии.
 * @param viewModel ViewModel таймера (инжектируется через Hilt).
 */
@Composable
fun TimerScreen(
    onFinished: () -> Unit,
    viewModel: TimerViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Анимация появления содержимого
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    // === Тактильная обратная связь ===
    // Вибрация с разной частотой и амплитудой в зависимости от эмоции.
    // Гнев — частая и сильная, Спокойствие — редкая и мягкая.
    LaunchedEffect(state.isRunning) {
        if (!state.isRunning) return@LaunchedEffect
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        while (state.isRunning) {
            // Интервал между вибрациями (мс) — чем «спокойнее» эмоция, тем реже
            val interval = when (state.emotion) {
                Emotion.ANGER -> 500L
                Emotion.ANXIETY -> 800L
                Emotion.JOY -> 1500L
                Emotion.SADNESS -> 2000L
                Emotion.CALM -> 3000L
            }
            // Амплитуда вибрации (0-255) — чем «агрессивнее» эмоция, тем сильнее
            val amplitude = when (state.emotion) {
                Emotion.ANGER -> 255
                Emotion.ANXIETY -> 180
                Emotion.JOY -> 100
                Emotion.SADNESS -> 60
                Emotion.CALM -> 40
            }
            vibrator.vibrate(VibrationEffect.createOneShot(80, amplitude))
            delay(interval)
        }
    }

    // После сохранения сессии — навигация назад
    if (state.saved) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Анимированный фон, уникальный для каждой эмоции
        EmotionBackground(state.emotion, state.isRunning)

        // Основное содержимое с анимацией входа
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 4 }
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Эмодзи с пульсирующим масштабом
                val emojiScale by rememberInfiniteTransition(label = "emoji").animateFloat(
                    initialValue = 1f, targetValue = 1.15f,
                    animationSpec = infiniteRepeatable(
                        tween(2000, easing = EaseInOutCubic), RepeatMode.Reverse
                    ), label = "es"
                )
                Text(
                    state.emotion.emoji,
                    fontSize = 64.sp,
                    modifier = Modifier.scale(emojiScale)
                )
                Spacer(Modifier.height(16.dp))

                // Цифры таймера с эффектом свечения
                AnimatedTimerDisplay(state.elapsedMs, state.emotion.color)

                Spacer(Modifier.height(8.dp))

                // Название эмоции с пульсирующей прозрачностью
                val labelAlpha by rememberInfiniteTransition(label = "lbl").animateFloat(
                    initialValue = 0.5f, targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
                    label = "la"
                )
                Text(
                    state.emotion.label,
                    fontSize = 18.sp,
                    color = state.emotion.color.copy(alpha = labelAlpha)
                )
                Spacer(Modifier.height(48.dp))

                // Элемент управления остановкой (анимированное появление/исчезновение)
                AnimatedVisibility(
                    visible = state.isRunning,
                    enter = fadeIn(tween(400)) + scaleIn(tween(400)),
                    exit = fadeOut(tween(300)) + scaleOut(tween(300))
                ) {
                    StopControl(state.emotion, context) { viewModel.stopTimer() }
                }
            }
        }
    }

    // Диалог ввода заметки после остановки
    if (state.showNoteDialog) {
        NoteDialog(
            emotion = state.emotion,
            duration = state.elapsedMs,
            onSave = viewModel::saveSession,
            onDismiss = viewModel::dismissDialog
        )
    }
}

// ==================== ТАЙМЕР ====================

/**
 * Анимированное отображение времени с эффектом свечения.
 *
 * Два наложенных текста: нижний — цветное свечение с пульсирующей
 * прозрачностью, верхний — белый основной текст.
 *
 * @param elapsedMs Прошедшее время в миллисекундах.
 * @param color Цвет свечения (цвет текущей эмоции).
 */
@Composable
private fun AnimatedTimerDisplay(elapsedMs: Long, color: Color) {
    val totalSeconds = elapsedMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val timeText = "%02d:%02d".format(minutes, seconds)

    // Пульсация прозрачности свечения
    val glowAlpha by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.1f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse), label = "ga"
    )

    Box(contentAlignment = Alignment.Center) {
        // Слой свечения (чуть крупнее, цветной, полупрозрачный)
        Text(
            timeText,
            fontSize = 58.sp,
            fontWeight = FontWeight.Light,
            color = color.copy(alpha = glowAlpha),
            letterSpacing = 4.sp
        )
        // Основной слой (белый)
        Text(
            timeText,
            fontSize = 56.sp,
            fontWeight = FontWeight.Light,
            color = Color.White,
            letterSpacing = 4.sp
        )
    }
}

// ==================== ЭЛЕМЕНТЫ ОСТАНОВКИ ====================

/**
 * Маршрутизатор элемента управления остановкой.
 * Для каждой эмоции отображает свой уникальный UI-элемент.
 */
@Composable
private fun StopControl(emotion: Emotion, context: Context, onStop: () -> Unit) {
    when (emotion) {
        Emotion.ANGER -> AngerStopButton(onStop)
        Emotion.ANXIETY -> AnxietyStopControl(context, onStop)
        Emotion.JOY -> JoyStopControl(onStop)
        Emotion.SADNESS -> SadnessStopButton(onStop)
        Emotion.CALM -> CalmStopControl(onStop)
    }
}

/**
 * Гнев: большая пульсирующая кнопка, требующая удержания 2 секунды.
 *
 * Круговой прогресс-индикатор показывает, сколько осталось удерживать.
 * Внешнее свечение усиливается по мере прогресса.
 * Если отпустить раньше — прогресс сбрасывается.
 */
@Composable
private fun AngerStopButton(onStop: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(progress, label = "anger")

    // Пульсация размера кнопки
    val pulseScale by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "ps"
    )

    // Пульсация свечения внешнего кольца
    val glowAlpha by rememberInfiniteTransition(label = "aglow").animateFloat(
        initialValue = 0.2f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(400), RepeatMode.Reverse), label = "ag"
    )

    // Отслеживание времени удержания
    LaunchedEffect(isPressed) {
        if (isPressed) {
            val start = System.currentTimeMillis()
            while (isPressed && progress < 1f) {
                progress = ((System.currentTimeMillis() - start) / 2000f).coerceAtMost(1f)
                delay(16) // ~60 FPS
            }
            if (progress >= 1f) onStop()
        } else {
            progress = 0f // Сброс при отпускании
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size((150 * pulseScale).dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            tryAwaitRelease()
                            isPressed = false
                        }
                    )
                }
        ) {
            // Внешнее свечение — усиливается с прогрессом
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color(0xFFFF4444).copy(alpha = glowAlpha * progress),
                    radius = size.minDimension / 2f
                )
            }
            // Круговой прогресс-индикатор
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.size(140.dp),
                color = Color(0xFFFF4444),
                trackColor = Color(0xFF441111),
                strokeWidth = 7.dp
            )
            Text("СТОП", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.height(16.dp))
        Text("Удерживай 2 сек", fontSize = 14.sp, color = Color(0xFF999999))
    }
}

/**
 * Тревога: стабилизация телефона через акселерометр.
 *
 * Пользователь должен удерживать телефон неподвижно 2 секунды.
 * Круговой прогресс показывает стабильность. Если телефон
 * сдвигается — прогресс сбрасывается, UI трясётся.
 * Порог движения: суммарное отклонение по XYZ < 0.5.
 */
@Composable
private fun AnxietyStopControl(context: Context, onStop: () -> Unit) {
    var stability by remember { mutableFloatStateOf(0f) }
    var stableTime by remember { mutableLongStateOf(0L) }
    val requiredStableMs = 2000L

    // Тряска UI при нестабильности
    val shakeOffset by rememberInfiniteTransition(label = "shake").animateFloat(
        initialValue = -2f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(100), RepeatMode.Reverse), label = "sh"
    )

    // Подписка на акселерометр
    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastValues = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Считаем суммарное изменение по трём осям
                val dx = abs(event.values[0] - lastValues[0])
                val dy = abs(event.values[1] - lastValues[1])
                val dz = abs(event.values[2] - lastValues[2])
                val movement = dx + dy + dz
                lastValues = event.values.copyOf()

                if (movement < 0.5f) {
                    // Телефон стабилен — накапливаем время
                    stableTime += 50
                    stability = (stableTime.toFloat() / requiredStableMs).coerceAtMost(1f)
                    if (stableTime >= requiredStableMs) onStop()
                } else {
                    // Движение — сброс
                    stableTime = 0L
                    stability = 0f
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(150.dp)
                // Тряска при нестабильности (стабильность < 50%)
                .offset(x = if (stability < 0.5f) shakeOffset.dp else 0.dp)
        ) {
            // Внешнее пульсирующее кольцо
            val ringAlpha by rememberInfiniteTransition(label = "aring").animateFloat(
                initialValue = 0.1f, targetValue = 0.4f,
                animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "ra"
            )
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color(0xFFFF9800).copy(alpha = ringAlpha),
                    radius = size.minDimension / 2f
                )
            }
            // Круговой прогресс стабилизации
            CircularProgressIndicator(
                progress = { stability },
                modifier = Modifier.size(140.dp),
                color = Color(0xFFFF9800),
                trackColor = Color(0xFF443300),
                strokeWidth = 7.dp
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${(stability * 100).toInt()}%",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Держи телефон ровно", fontSize = 14.sp, color = Color(0xFF999999))
    }
}

/**
 * Радость: весёлая прыгающая кнопка, останавливается любым нажатием.
 *
 * Кнопка подпрыгивает (bounce), пульсирует (scale) —
 * создавая игривое ощущение. Достаточно одного нажатия.
 */
@Composable
private fun JoyStopControl(onStop: () -> Unit) {
    // Подпрыгивание вверх-вниз
    val bounceAnim by rememberInfiniteTransition(label = "joy").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "b"
    )

    // Пульсация масштаба
    val scale by rememberInfiniteTransition(label = "jscale").animateFloat(
        initialValue = 0.95f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "js"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onStop,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEB3B)),
            modifier = Modifier
                .size(130.dp)
                .offset(y = (-12 * bounceAnim).dp) // Подпрыгивание
                .scale(scale),                      // Пульсация
            shape = CircleShape
        ) {
            Text("🎉", fontSize = 40.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text("Нажми!", fontSize = 14.sp, color = Color(0xFF999999))
    }
}

/**
 * Грусть: мягкая плавающая кнопка «Отпустить».
 *
 * Кнопка мягко покачивается вверх-вниз (floating) и пульсирует
 * прозрачностью — создавая ощущение тихой меланхолии.
 */
@Composable
private fun SadnessStopButton(onStop: () -> Unit) {
    // Пульсация прозрачности
    val alpha by rememberInfiniteTransition(label = "sad").animateFloat(
        initialValue = 0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2500, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "a"
    )

    // Мягкое парение вверх-вниз
    val floatY by rememberInfiniteTransition(label = "float").animateFloat(
        initialValue = 0f, targetValue = -6f,
        animationSpec = infiniteRepeatable(tween(3000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "fy"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onStop,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF5C6BC0).copy(alpha = alpha)
            ),
            modifier = Modifier
                .width(180.dp)
                .height(60.dp)
                .offset(y = floatY.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Text("Отпустить", fontSize = 18.sp, color = Color.White)
        }
    }
}

/**
 * Спокойствие: круг дыхания с тройным кольцом, двойной тап для остановки.
 *
 * Три концентрических кольца пульсируют с разной скоростью,
 * имитируя ритм дыхания. Размер всего элемента также
 * масштабируется (вдох/выдох). Остановка — двойным нажатием
 * (интервал между тапами < 400мс).
 */
@Composable
private fun CalmStopControl(onStop: () -> Unit) {
    var lastTapTime by remember { mutableLongStateOf(0L) }

    // Основная анимация дыхания (влияет на размер всего элемента)
    val breathe by rememberInfiniteTransition(label = "calm").animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "br"
    )

    // Вторичное кольцо — дышит в противофазе для глубины
    val ring2 by rememberInfiniteTransition(label = "ring2").animateFloat(
        initialValue = 1f, targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(4000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "r2"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size((150 * breathe).dp) // Размер «дышит»
                .pointerInput(Unit) {
                    detectTapGestures {
                        val now = System.currentTimeMillis()
                        // Двойной тап: два нажатия за 400мс
                        if (now - lastTapTime < 400) onStop()
                        lastTapTime = now
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                // Внешнее кольцо
                drawCircle(
                    color = Color(0xFF66BB6A).copy(alpha = 0.15f),
                    radius = size.minDimension / 2
                )
                // Среднее кольцо (пульсирует в противофазе)
                drawCircle(
                    color = Color(0xFF66BB6A).copy(alpha = ring2 * 0.3f),
                    radius = size.minDimension / 2.5f
                )
                // Внутренний круг
                drawCircle(
                    color = Color(0xFF66BB6A).copy(alpha = 0.5f),
                    radius = size.minDimension / 3.5f
                )
            }
            Text("Дыши", fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(16.dp))
        Text("Двойной тап", fontSize = 14.sp, color = Color(0xFF999999))
    }
}

// ==================== АНИМИРОВАННЫЕ ФОНЫ ====================

/** Маршрутизатор фона — выбирает анимированный фон по типу эмоции. */
@Composable
private fun EmotionBackground(emotion: Emotion, isRunning: Boolean) {
    when (emotion) {
        Emotion.ANGER -> AngerBackground(isRunning)
        Emotion.ANXIETY -> AnxietyBackground(isRunning)
        Emotion.JOY -> ConfettiBackground(isRunning)
        Emotion.SADNESS -> RainBackground(isRunning)
        Emotion.CALM -> CalmBackground(isRunning)
    }
}

/**
 * Гнев: двуслойная красная пульсация.
 * Два радиальных градиента пульсируют с разной частотой (700мс и 1100мс),
 * создавая эффект мерцающего огня.
 */
@Composable
private fun AngerBackground(isRunning: Boolean) {
    val intensity by rememberInfiniteTransition(label = "anger_bg").animateFloat(
        initialValue = 0f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "i"
    )
    val intensity2 by rememberInfiniteTransition(label = "anger_bg2").animateFloat(
        initialValue = 0.1f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "i2"
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF4444).copy(alpha = if (isRunning) intensity else 0.1f),
                    Color(0xFFFF2222).copy(alpha = if (isRunning) intensity2 else 0.05f),
                    Color(0xFF1A0000),
                    Color(0xFF121212)
                )
            )
        )
    )
}

/**
 * Тревога: пульсирующий оранжевый градиент с изменяющимся радиусом.
 * Радиус градиента «дышит» от 600 до 1000 пикселей,
 * создавая ощущение нарастающего беспокойства.
 */
@Composable
private fun AnxietyBackground(isRunning: Boolean) {
    val pulse by rememberInfiniteTransition(label = "anx_bg").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "p"
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF9800).copy(alpha = if (isRunning) pulse * 0.15f else 0.05f),
                    Color(0xFF1A1000),
                    Color(0xFF121212)
                ),
                radius = 600f + pulse * 400f
            )
        )
    )
}

/**
 * Радость: падающие разноцветные частицы конфетти.
 *
 * 40 частиц случайных цветов, размеров и скоростей падают сверху вниз
 * с синусоидальным покачиванием. Каждая частица сопровождается
 * маленьким «блеском» рядом.
 */
@Composable
private fun ConfettiBackground(isRunning: Boolean) {
    if (!isRunning) {
        Box(Modifier.fillMaxSize().background(Color(0xFF121212)))
        return
    }

    // Генерация частиц один раз при первой композиции
    val particles = remember {
        List(40) {
            ConfettiParticle(
                x = Random.nextFloat(),
                speed = 0.2f + Random.nextFloat() * 0.5f,
                color = listOf(
                    Color(0xFFFFEB3B), Color(0xFFFF4081), Color(0xFF448AFF),
                    Color(0xFF69F0AE), Color(0xFFFF6E40), Color(0xFFE040FB)
                ).random(),
                size = 4f + Random.nextFloat() * 10f,
                offset = Random.nextFloat(),
                rotation = Random.nextFloat() * 360f
            )
        }
    }

    // Линейная анимация времени для движения частиц
    val time by rememberInfiniteTransition(label = "conf").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "t"
    )

    Canvas(Modifier.fillMaxSize().background(Color(0xFF121212))) {
        particles.forEach { p ->
            val y = ((time * p.speed + p.offset) % 1f) * size.height
            val x = p.x * size.width + sin((y * 0.02f).toDouble()).toFloat() * 40f
            // Основная частица
            drawCircle(p.color.copy(alpha = 0.8f), radius = p.size, center = Offset(x, y))
            // Маленький блеск рядом
            drawCircle(
                p.color.copy(alpha = 0.4f),
                radius = p.size * 0.4f,
                center = Offset(x + p.size * 2, y - p.size)
            )
        }
    }
}

/**
 * Грусть: стекающие капли дождя на затемнённом фоне.
 *
 * 50 капель с разной скоростью, длиной и прозрачностью
 * стекают сверху вниз. Фон плавно затемняется при запуске
 * и осветляется при остановке (3 сек анимации).
 */
@Composable
private fun RainBackground(isRunning: Boolean) {
    // Генерация капель
    val drops = remember {
        List(50) {
            RainDrop(
                x = Random.nextFloat(),
                speed = 0.3f + Random.nextFloat() * 0.5f,
                length = 12f + Random.nextFloat() * 25f,
                offset = Random.nextFloat(),
                alpha = 0.2f + Random.nextFloat() * 0.4f
            )
        }
    }

    val time by rememberInfiniteTransition(label = "rain").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "t"
    )

    // Плавное затемнение фона
    val darkness by animateFloatAsState(
        if (isRunning) 0.7f else 0.3f,
        animationSpec = tween(3000), label = "d"
    )

    Canvas(
        Modifier.fillMaxSize().background(Color(0xFF0A0A1A).copy(alpha = darkness))
    ) {
        if (!isRunning) return@Canvas
        drops.forEach { d ->
            val y = ((time * d.speed + d.offset) % 1f) * size.height
            drawLine(
                Color(0xFF5C6BC0).copy(alpha = d.alpha),
                start = Offset(d.x * size.width, y),
                end = Offset(d.x * size.width + 1f, y + d.length),
                strokeWidth = 1.5f
            )
        }
    }
}

/**
 * Спокойствие: двуслойное зелёное «дыхание».
 *
 * Два радиальных градиента пульсируют с разной скоростью
 * (4 сек и 5.5 сек), создавая мягкое многослойное свечение.
 */
@Composable
private fun CalmBackground(isRunning: Boolean) {
    val breathe by rememberInfiniteTransition(label = "calm_bg").animateFloat(
        initialValue = 0.05f, targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(4000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "b"
    )
    val breathe2 by rememberInfiniteTransition(label = "calm_bg2").animateFloat(
        initialValue = 0.03f, targetValue = 0.1f,
        animationSpec = infiniteRepeatable(tween(5500, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "b2"
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFF66BB6A).copy(alpha = if (isRunning) breathe else 0.05f),
                    Color(0xFF81C784).copy(alpha = if (isRunning) breathe2 else 0.02f),
                    Color(0xFF001A00),
                    Color(0xFF121212)
                )
            )
        )
    )
}

// ==================== ДИАЛОГ ЗАМЕТКИ ====================

/**
 * Диалог ввода заметки после завершения сессии.
 *
 * Показывает эмодзи, название эмоции и длительность в заголовке.
 * Поле ввода с рамкой в цвете эмоции. Две кнопки:
 * «Сохранить» — сохраняет с заметкой, «Пропустить» — без заметки.
 */
@Composable
private fun NoteDialog(
    emotion: Emotion,
    duration: Long,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = {
            Text(
                "${emotion.emoji} ${emotion.label} — ${formatTime(duration)}",
                color = emotion.color
            )
        },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Как ты себя чувствуешь?", color = Color(0xFF666666)) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = emotion.color,
                    unfocusedBorderColor = Color(0xFF444444),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                maxLines = 4
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(note) }) {
                Text("Сохранить", color = emotion.color)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Пропустить", color = Color(0xFF999999))
            }
        }
    )
}

// ==================== ПРИВАТНЫЕ МОДЕЛИ ====================

/** Частица конфетти для фона радости. */
private data class ConfettiParticle(
    val x: Float,         // Горизонтальная позиция (0..1)
    val speed: Float,     // Скорость падения (множитель)
    val color: Color,     // Цвет частицы
    val size: Float,      // Радиус частицы (px)
    val offset: Float,    // Начальное вертикальное смещение (0..1)
    val rotation: Float   // Начальный угол поворота
)

/** Капля дождя для фона грусти. */
private data class RainDrop(
    val x: Float,         // Горизонтальная позиция (0..1)
    val speed: Float,     // Скорость падения (множитель)
    val length: Float,    // Длина капли (px)
    val offset: Float,    // Начальное вертикальное смещение (0..1)
    val alpha: Float      // Прозрачность капли
)

// ==================== УТИЛИТЫ ====================

/** Форматирует миллисекунды в строку "MM:SS". */
private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

/** Кубическая кривая ускорения/замедления для плавных анимаций дыхания. */
private val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
