package com.example.pulse.data.sensor

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.pulse.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

// Foreground Service untuk pemantauan langkah kontinu di background
class StepTrackingService : Service() {

    private lateinit var stepSensorManager: StepSensorManager
    private val CHANNEL_ID = "step_tracker_channel"
    private val NOTIFICATION_ID = 1001

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Default + serviceJob)

    override fun onCreate() {
        super.onCreate()
        stepSensorManager = StepSensorManager.getInstance(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initialSteps = stepSensorManager.loadTodaySteps()
        val initialDist = FitnessCalculator.calculateDistanceKm(initialSteps, 175.0, "Male")
        val notification = createNotification(initialSteps, initialDist)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        stepSensorManager.startListening()

        serviceScope.launch {
            stepSensorManager.stepCountState.collectLatest { steps ->
                updateNotification(steps)
            }
        }

        return START_STICKY
    }

    private fun updateNotification(steps: Int) {
        val distKm = FitnessCalculator.calculateDistanceKm(steps, 175.0, "Male")
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            notificationManager.notify(NOTIFICATION_ID, createNotification(steps, distKm))
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        stepSensorManager.stopListening()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SORA Step Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifikasi pemantauan langkah harian SORA"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(steps: Int, distanceKm: Double = 0.0): Notification {
        val distFormatted = String.format("%.2f km", distanceKm)
        val formattedSteps = String.format("%,d", steps).replace(',', '.')
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SORA - Step Tracker 🏃‍♂️")
            .setContentText("Langkah hari ini: $formattedSteps langkah • $distFormatted")
            .setSmallIcon(R.drawable.ic_footprints)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        fun startService(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val hasActivityRec = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasActivityRec) return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPostNotif = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasPostNotif) return
            }

            try {
                val intent = Intent(context, StepTrackingService::class.java)
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Ignore if permission or foreground start restricted
            }
        }
    }
}
