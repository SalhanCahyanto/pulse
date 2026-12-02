package com.example.pulse.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.example.pulse.R
import com.example.pulse.data.sensor.StepSensorManager
import com.example.pulse.util.ReminderPreferences

// CoroutineWorker untuk menjadwalkan notifikasi pengingat olahraga harian lokal
class DailyReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val CHANNEL_ID = "sora_daily_reminder"
    private val NOTIFICATION_ID = 2002

    override suspend fun doWork(): ListenableWorker.Result {
        try {
            if (!ReminderPreferences.isReminderEnabled(context)) {
                return ListenableWorker.Result.success()
            }

            val stepSensorManager = StepSensorManager.getInstance(context)
            val todaySteps = stepSensorManager.loadTodaySteps()
            val dailyGoal = 10000

            if (todaySteps < dailyGoal) {
                val remaining = dailyGoal - todaySteps
                showReminderNotification(remaining)
            }
            return ListenableWorker.Result.success()
        } catch (e: Exception) {
            return ListenableWorker.Result.retry()
        }
    }

    private fun showReminderNotification(remainingSteps: Int) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SORA Pengingat Olahraga Harian",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi pengingat harian untuk mencapai target kebugaran"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val formattedRemaining = String.format("%,d", remainingSteps).replace(',', '.')
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fire)
            .setContentTitle("Waktunya Berolahraga! 🏃‍♂️")
            .setContentText("Sisa $formattedRemaining langkah lagi untuk mencapai target hari ini! Mari selesaikan bersama SORA!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
