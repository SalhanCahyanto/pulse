package com.example.pulse.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.pulse.R

// Kelas Pembantu Utilitas Notifikasi Native Android untuk SORA
object NotificationHelper {

    private const val CHANNEL_ID = "sora_notifications_channel"
    private const val CHANNEL_NAME = "SORA Fitness Notifications"
    private const val NOTIFICATION_ID_TEST = 3003
    private const val NOTIFICATION_ID_GOAL = 3004
    private const val NOTIFICATION_ID_STREAK = 3005
    private const val NOTIFICATION_ID_WEEKLY = 3006

    private fun canSendNotification(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun createChannelIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Kanal notifikasi pencapaian, streak, dan pengingat SORA"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    // 1. Goal Achieved Notification (Pencapaian Target Harian)
    fun showGoalAchievedNotification(context: Context, userName: String, goalType: String = "Langkah") {
        if (!canSendNotification(context)) return
        createChannelIfNeeded(context)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_zap)
            .setContentTitle("🎉 Target $goalType Tercapai!")
            .setContentText("Selamat $userName! Anda telah menyelesaikan 100% target $goalType harian hari ini!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_GOAL, notification)
    }

    // 2. Daily Reminder & Streak Saver Notification
    fun showDailyStreakReminderNotification(context: Context, streakDays: Int) {
        if (!canSendNotification(context)) return
        createChannelIfNeeded(context)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fire)
            .setContentTitle("🔥 Jaga Streak Olahragamu!")
            .setContentText("Jangan biarkan streak $streakDays hari Anda terputus! Yuk selesaikan sisa langkah hari ini bersama SORA.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_STREAK, notification)
    }

    // 3. Weekly Summary Notification
    fun showWeeklySummaryNotification(context: Context, totalDistanceKm: Double, totalCaloriesKcal: Int) {
        if (!canSendNotification(context)) return
        createChannelIfNeeded(context)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chart_line)
            .setContentTitle("📊 Ringkasan Mingguan SORA")
            .setContentText("Minggu ini Anda telah menempuh $totalDistanceKm km dan membakar $totalCaloriesKcal kcal! Pertahankan ritmemu 🚀")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_WEEKLY, notification)
    }

    // 4. Test Notification Instan untuk Demo/Presentasi
    fun showInstantNotification(
        context: Context,
        title: String = "SORA - Pengingat Olahraga 🏃‍♂️",
        message: String = "Semangat! Mari capai target langkah dan bakar kalorimu hari ini! 🔥"
    ) {
        if (!canSendNotification(context)) return
        createChannelIfNeeded(context)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fire)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_TEST, notification)
    }

    // 5. Community Response Notification (Like & Komentar Real-time)
    fun showCommunityResponseNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = System.currentTimeMillis().toInt()
    ) {
        if (!canSendNotification(context)) return
        createChannelIfNeeded(context)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        try {
            notificationManager.notify(notificationId, notification)
        } catch (_: Exception) {}
    }
}
