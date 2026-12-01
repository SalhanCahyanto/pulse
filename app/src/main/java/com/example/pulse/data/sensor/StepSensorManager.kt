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

// Manajer Sensor Langkah Hardware dengan penanganan offset harian & mode simulasi demo
class StepSensorManager(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var stepCounterSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private var stepDetectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

    private val prefs = context.getSharedPreferences("step_sensor_prefs", Context.MODE_PRIVATE)

    private val _stepCountState = MutableStateFlow(0)
    val stepCountState: StateFlow<Int> = _stepCountState.asStateFlow()

    init {
        loadTodaySteps()
    }

    // Memuat offset dan manual steps dari SharedPreferences untuk tanggal hari ini
    fun loadTodaySteps(): Int {
        val todayDate = getTodayDateString()
        val lastDate = prefs.getString("last_date", "") ?: ""

        if (lastDate != todayDate) {
            // Pergantian tanggal -> Reset offset dan langkah manual
            prefs.edit()
                .putString("last_date", todayDate)
                .putInt("step_offset", -1)
                .putInt("manual_steps", 0)
                .apply()
            _stepCountState.value = 0
            return 0
        } else {
            val manual = prefs.getInt("manual_steps", 0)
            _stepCountState.value = manual
            return manual
        }
    }

    // Memulai pemantauan sensor
    fun startListening() {
        stepCounterSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        } ?: stepDetectorSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    // Menghentikan pemantauan sensor
    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val todayDate = getTodayDateString()
        val lastDate = prefs.getString("last_date", "") ?: ""
        var offset = prefs.getInt("step_offset", -1)
        var manual = prefs.getInt("manual_steps", 0)

        if (event.sensor.type == Sensor.TYPE_STEP_COUNTER) {
            val rawSteps = event.values[0].toInt()

            if (lastDate != todayDate || offset == -1) {
                offset = rawSteps
                manual = 0
                prefs.edit()
                    .putString("last_date", todayDate)
                    .putInt("step_offset", offset)
                    .putInt("manual_steps", 0)
                    .apply()
            }

            val hardwareCalculated = (rawSteps - offset).coerceAtLeast(0)
            val totalSteps = hardwareCalculated + manual
            _stepCountState.value = totalSteps
        } else if (event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
            if (event.values[0] == 1.0f) {
                manual += 1
                prefs.edit()
                    .putString("last_date", todayDate)
                    .putInt("manual_steps", manual)
                    .apply()
                _stepCountState.value = manual
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // Fitur Simulasi / Demo: Menambah +500 langkah secara instan untuk kebutuhan presentasi
    fun addSimulatedSteps(additionalSteps: Int = 500): Int {
        val todayDate = getTodayDateString()
        val currentManual = prefs.getInt("manual_steps", 0)
        val newManual = currentManual + additionalSteps

        prefs.edit()
            .putString("last_date", todayDate)
            .putInt("manual_steps", newManual)
            .apply()

        val newTotal = _stepCountState.value + additionalSteps
        _stepCountState.value = newTotal
        return newTotal
    }

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
}
