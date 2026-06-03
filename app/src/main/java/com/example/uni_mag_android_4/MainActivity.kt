package com.example.uni_mag_android_4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat

class MainActivity : ComponentActivity() {
    // Уникальный ID канала (требуется начиная с Android 8.0)
    private val channelId = "my_app_notifications"
    private val channelName = "Важные уведомления"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Создаем канал уведомлений при запуске приложения
        createNotificationChannel()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NotificationScreen(channelId)
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(channelId, channelName, importance).apply {
                description = "Канал для демонстрационных уведомлений"
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}

@Composable
fun NotificationScreen(channelId: String) {
    val context = LocalContext.current

    // Переменная для отслеживания статуса разрешения на уведомления
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // На Android 13+ проверяем реальное разрешение
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                // На старых версиях разрешение дается при установке
                true
            }
        )
    }

    // Лаунчер для запроса системного разрешения
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = {
                if (hasNotificationPermission) {
                    // Если разрешение есть — отправляем уведомление
                    sendStatusBarNotification(context, channelId)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // Если разрешения нет (на Android 13+) — запрашиваем его у пользователя
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        ) {
            Text(text = "Отправить уведомление")
        }
    }
}

// Функция для формирования и отправки уведомления
fun sendStatusBarNotification(context: Context, channelId: String) {
    // 1. Создаем Интент, который указывает, какую активити открыть (MainActivity)
    val intent = Intent(context, MainActivity::class.java).apply {
        // Флаги сброса стека, чтобы не плодить копии активити при повторных кликах
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }

    // 2. Оборачиваем Intent в PendingIntent, чтобы система могла выполнить его от лица нашего приложения
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    } else {
        PendingIntent.FLAG_UPDATE_CURRENT
    }

    val pendingIntent = PendingIntent.getActivity(
        context,
        0, // ID запроса
        intent,
        flags
    )

    // 3. Собираем само уведомление через NotificationCompat.Builder
    val notificationBuilder = NotificationCompat.Builder(context, channelId)
        // Иконка обязательна, используем стандартную системную иконку колокольчика/инфо
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Привет из Compose!")
        .setContentText("Нажмите сюда, чтобы вернуться в приложение.")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        // Привязываем наш клик-интент
        .setContentIntent(pendingIntent)
        // Уведомление автоматически исчезнет из шторки после клика по нему
        .setAutoCancel(true)

    // 4. Отправляем уведомление через менеджер системы
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    // 101 — это уникальный ID конкретного уведомления (может быть любым числом)
    notificationManager.notify(101, notificationBuilder.build())
}
