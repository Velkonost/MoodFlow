package com.moodflow

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Класс приложения MoodFlow.
 *
 * Аннотация [@HiltAndroidApp] запускает генерацию кода Hilt и создаёт
 * корневой компонент для внедрения зависимостей. Является обязательной
 * точкой входа для Dagger Hilt.
 *
 * Указан в AndroidManifest.xml как `android:name=".MoodFlowApp"`.
 */
@HiltAndroidApp
class MoodFlowApp : Application()
