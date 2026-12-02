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

// Manajer Sensor Langkah Hardware dengan penanganan offset harian, fallback akselerometer, mode simulasi, & pemisahan UID
class StepSensorManager(private val context: Context) : SensorEventListener {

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

    private var lastAccelStepTime = 0L
    private val accelThreshold = 12.5f
    private val accelCooldownMs = 300L

    init {
        loadTodaySteps()
    }

    fun setCurrentUid(uid: String) {
        currentUid = uid
        if (uid.isBlank()) {
            _stepCountState.value = 0
        } else {
            loadTodaySteps(uid)
        }
    }

    private fun getKey(baseKey: String): String {
        return if (currentUid.isNotBlank()) "${baseKey}_$currentUid" else baseKey
    }

    // Memuat total langkah hari ini berdasarkan UID aktif
    fun loadTodaySteps(uid: String = currentUid): Int {
        if (uid.isNotBlank()) {
            currentUid = uid
        }
        if (currentUid.isBlank()) {
            _stepCountState.value = 0
            return 0
        }

        val todayDate = getTodayDateString()
        val lastDateKey = getKey("last_date")
        val offsetKey = getKey("step_offset")
        val hwKey = getKey("hardware_steps_today")
        val manualKey = getKey("manual_steps")

        val lastDate = prefs.getString(lastDateKey, "") ?: ""

        if (lastDate != todayDate) {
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
    }

    // Memulai pemantauan sensor (Prioritas: Step Counter -> Step Detector -> Accelerometer Fallback)
    fun startListening() {
        when {
            stepCounterSensor != null -> {
                sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_UI)
            }
            stepDetectorSensor != null -> {
                sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_UI)
            }
            accelerometerSensor != null -> {
                sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    // Menghentikan pemantauan sensor
    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (currentUid.isBlank()) return

        val todayDate = getTodayDateString()
        val lastDateKey = getKey("last_date")
        val offsetKey = getKey("step_offset")
        val hwKey = getKey("hardware_steps_today")
        val manualKey = getKey("manual_steps")

        val lastDate = prefs.getString(lastDateKey, "") ?: ""
        var offset = prefs.getInt(offsetKey, -1)
        var manual = prefs.getInt(manualKey, 0)

        if (lastDate != todayDate) {
            offset = -1
            manual = 0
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
                if (offset == -1) {
                    offset = rawSteps
                    prefs.edit().putInt(offsetKey, offset).apply()
                }

                val hardwareCalculated = (rawSteps - offset).coerceAtLeast(0)
                prefs.edit().putInt(hwKey, hardwareCalculated).apply()

                val totalSteps = hardwareCalculated + manual
                _stepCountState.value = totalSteps
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                if (event.values[0] == 1.0f) {
                    manual += 1
                    prefs.edit()
                        .putString(lastDateKey, todayDate)
                        .putInt(manualKey, manual)
                        .apply()
                    val hardwareSteps = prefs.getInt(hwKey, 0)
                    _stepCountState.value = hardwareSteps + manual
                }
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()

                val currentTime = System.currentTimeMillis()
                if (magnitude > accelThreshold && (currentTime - lastAccelStepTime) > accelCooldownMs) {
                    lastAccelStepTime = currentTime
                    manual += 1
                    prefs.edit()
                        .putString(lastDateKey, todayDate)
                        .putInt(manualKey, manual)
                        .apply()
                    val hardwareSteps = prefs.getInt(hwKey, 0)
                    _stepCountState.value = hardwareSteps + manual
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // Fitur Simulasi / Demo: Menambah +500 langkah secara instan untuk kebutuhan presentasi
    fun addSimulatedSteps(additionalSteps: Int = 500): Int {
        if (currentUid.isBlank()) return 0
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
        if (currentUid.isBlank()) return 0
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
