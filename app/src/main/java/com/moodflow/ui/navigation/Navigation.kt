package com.moodflow.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Экраны нижней навигации приложения.
 *
 * Определяет три основных раздела, отображаемых в BottomNavigationBar:
 * колесо эмоций (таймер), дневник сессий и сводка (статистика).
 *
 * @property route Маршрут для Navigation Compose.
 * @property title Отображаемое название вкладки (на русском).
 * @property icon Иконка вкладки из Material Icons (Rounded).
 */
enum class Screen(val route: String, val title: String, val icon: ImageVector) {
    Home("home", "Таймер", Icons.Rounded.Timer),
    Diary("diary", "Дневник", Icons.Rounded.Book),
    Stats("stats", "Сводка", Icons.Rounded.BarChart);
}

/** Шаблон маршрута для экрана таймера с параметром эмоции. */
const val TIMER_ROUTE = "timer/{emotion}"

/** Формирует конкретный маршрут таймера для переданной эмоции. */
fun timerRoute(emotion: String) = "timer/$emotion"
