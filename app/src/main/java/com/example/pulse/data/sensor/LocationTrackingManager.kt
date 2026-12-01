package com.example.pulse.data.sensor

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class WorkoutSessionState(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val isSimulating: Boolean = false,
    val durationSeconds: Long = 0L,
    val distanceKm: Double = 0.0,
    val stepsCount: Int = 0,
    val caloriesKcal: Int = 0,
    val paceText: String = "0'00\" /km",
    val routePoints: List<Pair<Double, Double>> = emptyList() // List of (Lat, Lng)
)

class LocationTrackingManager(private val context: Context) : LocationListener {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _sessionState = MutableStateFlow(WorkoutSessionState())
    val sessionState: StateFlow<WorkoutSessionState> = _sessionState.asStateFlow()

    private var timerJob: Job? = null
    private var simulationJob: Job? = null
    private val managerScope = CoroutineScope(Dispatchers.Main)

    private var lastLocation: Location? = null

    @SuppressLint("MissingPermission")
    fun startTracking() {
        stopTracking()
        _sessionState.value = WorkoutSessionState(isTracking = true, isPaused = false)
        lastLocation = null

        startTimer()

        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 2f, this)
            } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 2f, this)
            }
        } catch (_: Exception) {
            // Permission or provider unavailable fallback
        }
    }

    fun pauseTracking() {
        _sessionState.update { it.copy(isPaused = true) }
    }

    fun resumeTracking() {
        _sessionState.update { it.copy(isPaused = false) }
    }

    fun stopTracking() {
        timerJob?.cancel()
        simulationJob?.cancel()
        timerJob = null
        simulationJob = null
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {}
        _sessionState.update { it.copy(isTracking = false, isPaused = false, isSimulating = false) }
    }

    fun startGpsSimulation() {
        stopTracking()
        _sessionState.value = WorkoutSessionState(isTracking = true, isPaused = false, isSimulating = true)
        startTimer()

        simulationJob = managerScope.launch {
            var currentLat = -6.175392
            var currentLng = 106.827153
            var angle = 0.0

            while (_sessionState.value.isTracking) {
                if (!_sessionState.value.isPaused) {
                    currentLat += 0.00015 * Math.cos(angle)
                    currentLng += 0.00018 * Math.sin(angle)
                    angle += 0.25
                    processNewLocation(currentLat, currentLng)
                }
                delay(1000L)
            }
        }
    }

    override fun onLocationChanged(location: Location) {
        if (_sessionState.value.isPaused || !_sessionState.value.isTracking) return
        processNewLocation(location.latitude, location.longitude)
    }

    @Deprecated("Deprecated in API 29")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    private fun processNewLocation(lat: Double, lng: Double) {
        val currentPoints = _sessionState.value.routePoints.toMutableList()
        val newPoint = Pair(lat, lng)
        currentPoints.add(newPoint)

        var addedDistKm = 0.0
        val lastLoc = lastLocation
        if (lastLoc != null) {
            val results = FloatArray(1)
            Location.distanceBetween(lastLoc.latitude, lastLoc.longitude, lat, lng, results)
            val meters = results[0]
            if (meters in 0.5..100.0) {
                addedDistKm = meters / 1000.0
            }
        }

        val newLoc = Location("dummy").apply {
            latitude = lat
            longitude = lng
        }
        lastLocation = newLoc

        val totalDistKm = Math.round((_sessionState.value.distanceKm + addedDistKm) * 100.0) / 100.0
        val steps = (totalDistKm * 1350).toInt()
        val calories = (totalDistKm * 62.0 * 0.75).roundToInt().coerceAtLeast(0)

        val durationSec = _sessionState.value.durationSeconds
        val paceText = if (totalDistKm > 0.01 && durationSec > 0) {
            val totalMinutes = durationSec / 60.0
            val paceVal = totalMinutes / totalDistKm
            val paceMin = paceVal.toInt()
            val paceSec = ((paceVal - paceMin) * 60).toInt()
            "$paceMin'${String.format("%02d", paceSec)}\" /km"
        } else "0'00\" /km"

        _sessionState.update {
            it.copy(
                distanceKm = totalDistKm,
                stepsCount = steps,
                caloriesKcal = calories,
                paceText = paceText,
                routePoints = currentPoints
            )
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = managerScope.launch {
            while (_sessionState.value.isTracking) {
                delay(1000L)
                if (!_sessionState.value.isPaused) {
                    _sessionState.update { currentState ->
                        val newSec = currentState.durationSeconds + 1
                        val dist = currentState.distanceKm
                        val paceText = if (dist > 0.01) {
                            val totalMinutes = newSec / 60.0
                            val paceVal = totalMinutes / dist
                            val paceMin = paceVal.toInt()
                            val paceSec = ((paceVal - paceMin) * 60).toInt()
                            "$paceMin'${String.format("%02d", paceSec)}\" /km"
                        } else "0'00\" /km"

                        currentState.copy(
                            durationSeconds = newSec,
                            paceText = paceText
                        )
                    }
                }
            }
        }
    }
}
