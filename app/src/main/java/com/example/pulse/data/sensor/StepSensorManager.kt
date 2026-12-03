package com.example.pulse.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

// Singleton Manajer Sensor Langkah Hardware dengan filter anti-false-step, filter cadence, buffer konfirmasi, & mode simulasi
class StepSensorManager private constructor(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var stepCounterSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private var stepDetectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private var accelerometerSensor: Sensor? = if (stepCounterSensor == null && stepDetectorSensor == null) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    } else null

    private val prefs = context.getSharedPreferences("step_sensor_prefs", Context.MODE_PRIVATE)

    private val _stepCountState = MutableStateFlow(0)
    val stepCountState: StateFlow<Int> = _stepCountState.asStateFlow()

    private var currentUid: String = ""

    // Filter Cadence & Buffer Konfirmasi Langkah (Anti-Gerakan Tangan Sesaat)
    private var lastStepTimestamp = 0L
    private var pendingStepBuffer = 0
    private var lastRawHardwareSteps = -1

    // Low-Pass Filter untuk isolasi gravitasi pada Akselerometer Fallback
    private val gravity = FloatArray(3)
    private val alpha = 0.8f

    init {
        loadTodaySteps()
    }

    companion object {
        @Volatile
        private var INSTANCE: StepSensorManager? = null

        fun getInstance(context: Context): StepSensorManager {
            return INSTANCE ?: synchronized(this) {
                val instance = StepSensorManager(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    fun setCurrentUid(uid: String) {
        currentUid = uid
        if (uid.isBlank()) {
            _stepCountState.value = 0
        } else {
            loadTodaySteps(uid)
        }
    }

    fun onUserAuthenticated(uid: String): Int {
        if (uid.isNotBlank()) {
            currentUid = uid
        }
        val steps = loadTodaySteps(currentUid)
        refreshListener()
        return steps
    }

    private fun getKey(baseKey: String): String {
        return if (currentUid.isNotBlank()) "${baseKey}_$currentUid" else baseKey
    }

    // Memuat total langkah hari ini berdasarkan UID aktif (hardware_steps_today + manual_steps)
    fun loadTodaySteps(uid: String = currentUid): Int {
        if (uid.isNotBlank()) {
            currentUid = uid
        }

        val todayDate = getTodayDateString()
        val lastDateKey = getKey("last_date")
        val offsetKey = getKey("step_offset")
        val hwKey = getKey("hardware_steps_today")
        val manualKey = getKey("manual_steps")

        val lastDate = prefs.getString(lastDateKey, "") ?: ""

        if (lastDate != todayDate) {
            lastStepTimestamp = 0L
            pendingStepBuffer = 0
            lastRawHardwareSteps = -1
            prefs.edit()
                .putString(lastDateKey, todayDate)
                .putInt(offsetKey, -1)
                .putInt(hwKey, 0)
                .putInt(manualKey, 0)
                .apply()
            _stepCountState.value = 0
            return 0
        } else {
            val hardwareSteps = prefs.getInt(hwKey, 0)
            val manualSteps = prefs.getInt(manualKey, 0)
            val totalToday = hardwareSteps + manualSteps
            _stepCountState.value = totalToday
            return totalToday
        }
    }

    // Sinkronkan langkah jika Firestore memiliki nilai lebih tinggi dari lokal sensor
    fun syncTodaySteps(uid: String, minSteps: Int): Int {
        if (uid.isBlank()) return 0
        currentUid = uid
        val currentSensorSteps = loadTodaySteps(uid)
        if (minSteps > currentSensorSteps) {
            val diff = minSteps - currentSensorSteps
            val manualKey = getKey("manual_steps")
            val currentManual = prefs.getInt(manualKey, 0)
            val newManual = currentManual + diff
            prefs.edit()
                .putString(getKey("last_date"), getTodayDateString())
                .putInt(manualKey, newManual)
                .apply()
            _stepCountState.value = minSteps
            return minSteps
        }
        return currentSensorSteps
    }

    fun resetUserSensorState() {
        currentUid = ""
        _stepCountState.value = 0
        lastStepTimestamp = 0L
        pendingStepBuffer = 0
        lastRawHardwareSteps = -1
    }

    // Refresh listener sensor saat izin runtime baru saja diberikan oleh pengguna
    fun refreshListener() {
        stopListening()
        startListening()
    }

    // Memulai pemantauan sensor dengan prioritas tunggal & membatalkan listener ganda
    fun startListening() {
        stopListening()
        when {
            stepCounterSensor != null -> {
                sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_UI)
            }
            stepDetectorSensor != null -> {
                sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_UI)
            }
            accelerometerSensor != null -> {
                sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    // Menghentikan pemantauan sensor
    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        val todayDate = getTodayDateString()
        val lastDateKey = getKey("last_date")
        val offsetKey = getKey("step_offset")
        val hwKey = getKey("hardware_steps_today")
        val manualKey = getKey("manual_steps")

        val lastDate = prefs.getString(lastDateKey, "") ?: ""

        if (lastDate != todayDate) {
            lastStepTimestamp = 0L
            pendingStepBuffer = 0
            lastRawHardwareSteps = -1
            prefs.edit()
                .putString(lastDateKey, todayDate)
                .putInt(offsetKey, -1)
                .putInt(hwKey, 0)
                .putInt(manualKey, 0)
                .apply()
        }

        when (event.sensor.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                val rawSteps = event.values[0].toInt()
                if (lastRawHardwareSteps == -1) {
                    lastRawHardwareSteps = rawSteps
                    return
                }
                val candidateCount = rawSteps - lastRawHardwareSteps
                if (candidateCount > 0) {
                    lastRawHardwareSteps = rawSteps
                    processCandidateSteps(candidateCount)
                }
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                if (event.values[0] == 1.0f) {
                    processCandidateSteps(1)
                }
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                // Low-Pass Filter untuk mengisolasi gravitasi
                gravity[0] = alpha * gravity[0] + (1 - alpha) * x
                gravity[1] = alpha * gravity[1] + (1 - alpha) * y
                gravity[2] = alpha * gravity[2] + (1 - alpha) * z

                val linearX = x - gravity[0]
                val linearY = y - gravity[1]
                val linearZ = z - gravity[2]

                val linearAccMagnitude = sqrt((linearX * linearX + linearY * linearY + linearZ * linearZ).toDouble()).toFloat()

                // Ambang batas hentakan langkah nyata (>= 3.2 m/s²)
                if (linearAccMagnitude >= 3.2f) {
                    processCandidateSteps(1)
                }
            }
        }
    }

    // Algoritma Filter Cadence Kecepatan Langkah & Buffer Konfirmasi Minimal 5 Langkah
    private fun processCandidateSteps(candidatesCount: Int) {
        val now = System.currentTimeMillis()

        for (_i in 0 until candidatesCount) {
            val deltaMs = if (lastStepTimestamp == 0L) 500L else (now - lastStepTimestamp)

            if (deltaMs < 280L) {
                // Cadence Filter: Guncangan/kocokan tangan terlalu cepat (< 280ms), abaikan
                continue
            }

            if (deltaMs > 2000L) {
                // Jeda terlalu lama (> 2s): Reset buffer ke 1 untuk ritme jalan baru
                pendingStepBuffer = 1
                lastStepTimestamp = now
                continue
            }

            // Ritme langkah manusia normal (280ms <= deltaMs <= 2000ms)
            lastStepTimestamp = now
            pendingStepBuffer++

            if (pendingStepBuffer == 5) {
                // Berhasil terkonfirmasi berjalan berirama (5 langkah berurutan)! Masukkan 5 langkah sekaligus
                commitConfirmedSteps(5)
            } else if (pendingStepBuffer > 5) {
                // Ritme berjalan berlanjut secara konstan: Masukkan +1 langkah secara real-time
                commitConfirmedSteps(1)
            }
        }
    }

    // Memasukkan langkah terkonfirmasi ke SharedPreferences & memicu update StateFlow
    private fun commitConfirmedSteps(confirmedStepsCount: Int) {
        val todayDate = getTodayDateString()
        val lastDateKey = getKey("last_date")
        val hwKey = getKey("hardware_steps_today")
        val manualKey = getKey("manual_steps")

        val lastDate = prefs.getString(lastDateKey, "") ?: ""
        var manual = prefs.getInt(manualKey, 0)
        var hwSteps = prefs.getInt(hwKey, 0)

        if (lastDate != todayDate) {
            manual = 0
            hwSteps = 0
            prefs.edit()
                .putString(lastDateKey, todayDate)
                .putInt(getKey("step_offset"), -1)
                .putInt(hwKey, 0)
                .putInt(manualKey, 0)
                .apply()
        }

        hwSteps += confirmedStepsCount
        prefs.edit()
            .putString(lastDateKey, todayDate)
            .putInt(hwKey, hwSteps)
            .apply()

        val newTotal = hwSteps + manual
        _stepCountState.value = newTotal
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // Fitur Simulasi / Demo: Menambah +500 langkah secara instan (Bypass Buffer Konfirmasi)
    fun addSimulatedSteps(additionalSteps: Int = 500): Int {
        val todayDate = getTodayDateString()
        val manualKey = getKey("manual_steps")
        val hwKey = getKey("hardware_steps_today")

        val currentManual = prefs.getInt(manualKey, 0)
        val newManual = currentManual + additionalSteps

        prefs.edit()
            .putString(getKey("last_date"), todayDate)
            .putInt(manualKey, newManual)
            .apply()

        val hardwareSteps = prefs.getInt(hwKey, 0)
        val newTotal = hardwareSteps + newManual
        _stepCountState.value = newTotal
        return newTotal
    }

    // Reset langkah simulasi manual untuk pengujian emulator
    fun resetSimulatedSteps(): Int {
        val todayDate = getTodayDateString()
        val manualKey = getKey("manual_steps")
        val hwKey = getKey("hardware_steps_today")

        prefs.edit()
            .putString(getKey("last_date"), todayDate)
            .putInt(manualKey, 0)
            .apply()

        val hardwareSteps = prefs.getInt(hwKey, 0)
        _stepCountState.value = hardwareSteps
        return hardwareSteps
    }

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
}
