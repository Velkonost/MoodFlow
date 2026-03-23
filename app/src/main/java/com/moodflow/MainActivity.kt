package com.moodflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.moodflow.ui.navigation.Screen
import com.moodflow.ui.navigation.TIMER_ROUTE
import com.moodflow.ui.navigation.timerRoute
import com.moodflow.ui.screen.diary.DiaryScreen
import com.moodflow.ui.screen.home.HomeScreen
import com.moodflow.ui.screen.stats.StatsScreen
import com.moodflow.ui.screen.timer.TimerScreen
import com.moodflow.ui.theme.MoodFlowTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Единственная Activity приложения MoodFlow.
 *
 * Использует edge-to-edge режим для полноэкранного отображения
 * (статус-бар и навигационная панель прозрачны). Весь UI построен
 * на Jetpack Compose с навигацией через Navigation Compose.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoodFlowTheme {
                MoodFlowNavigation()
            }
        }
    }
}

/**
 * Корневой навигационный компонент приложения.
 *
 * Содержит:
 * - [Scaffold] с анимированным BottomNavigationBar (скрывается на экране таймера)
 * - [NavHost] с четырьмя маршрутами: Home, Timer, Diary, Stats
 *
 * Переходы между вкладками используют fade-анимацию (300мс).
 * Переход к таймеру — fade + slide снизу вверх (400мс).
 * Возврат из таймера — fade + slide сверху вниз (300мс).
 */
@Composable
private fun MoodFlowNavigation() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Нижняя панель видна только на основных экранах (не на таймере)
    val showBottomBar = currentRoute in Screen.entries.map { it.route }

    Scaffold(
        containerColor = Color(0xFF121212),
        bottomBar = {
            // Анимированное появление/скрытие нижней панели
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(tween(300)) { it },
                exit = slideOutVertically(tween(300)) { it }
            ) {
                NavigationBar(containerColor = Color(0xFF1A1A1A)) {
                    Screen.entries.forEach { screen ->
                        NavigationBarItem(
                            selected = currentRoute == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    // Возвращаемся к корню, чтобы не копить BackStack
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(screen.icon, contentDescription = screen.title) },
                            label = { Text(screen.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFFBB86FC),
                                selectedTextColor = Color(0xFFBB86FC),
                                unselectedIconColor = Color(0xFF666666),
                                unselectedTextColor = Color(0xFF666666),
                                indicatorColor = Color(0xFF2A2A2A)
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(padding),
            // Анимации переходов по умолчанию для всех экранов
            enterTransition = { fadeIn(tween(300)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(300)) },
            popExitTransition = { fadeOut(tween(200)) }
        ) {
            // Главный экран — колесо эмоций
            composable(Screen.Home.route) {
                HomeScreen(onStartSession = { emotion ->
                    navController.navigate(timerRoute(emotion.name))
                })
            }

            // Экран таймера — с уникальными анимациями перехода
            composable(
                route = TIMER_ROUTE,
                arguments = listOf(navArgument("emotion") { type = NavType.StringType }),
                enterTransition = {
                    fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 2 }
                },
                exitTransition = {
                    fadeOut(tween(300)) + slideOutVertically(tween(300)) { -it / 4 }
                },
                popExitTransition = {
                    fadeOut(tween(300)) + slideOutVertically(tween(300)) { it / 2 }
                }
            ) {
                TimerScreen(onFinished = {
                    navController.popBackStack(Screen.Home.route, false)
                })
            }

            // Дневник — список сессий
            composable(Screen.Diary.route) {
                DiaryScreen()
            }

            // Сводка — статистика по эмоциям
            composable(Screen.Stats.route) {
                StatsScreen()
            }
        }
    }
}
