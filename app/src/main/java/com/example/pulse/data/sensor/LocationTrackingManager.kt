package com.example.pulse.data.sensor

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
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

class LocationTrackingManager(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)

    private val _sessionState = MutableStateFlow(WorkoutSessionState())
    val sessionState: StateFlow<WorkoutSessionState> = _sessionState.asStateFlow()

    private val _currentDeviceLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val currentDeviceLocation: StateFlow<Pair<Double, Double>?> = _currentDeviceLocation.asStateFlow()

    private var timerJob: Job? = null
    private var simulationJob: Job? = null
    private val managerScope = CoroutineScope(Dispatchers.Main)

    private var lastLocation: Location? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            _currentDeviceLocation.value = Pair(location.latitude, location.longitude)

            if (_sessionState.value.isPaused || !_sessionState.value.isTracking || _sessionState.value.isSimulating) return
            processNewLocation(location.latitude, location.longitude)
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchInitialLocation() {
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    _currentDeviceLocation.value = Pair(loc.latitude, loc.longitude)
                }
            }
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        _currentDeviceLocation.value = Pair(loc.latitude, loc.longitude)
                    }
                }
        } catch (_: Exception) {
            // Permission or provider unavailable fallback
        }
    }

    @SuppressLint("MissingPermission")
    fun startTracking() {
        stopTracking()
        _sessionState.value = WorkoutSessionState(isTracking = true, isPaused = false)
        lastLocation = null

        startTimer()

        try {
            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
                .setMinUpdateDistanceMeters(2f)
                .build()

            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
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
            fusedLocationClient.removeLocationUpdates(locationCallback)
        } catch (_: Exception) {}
        _sessionState.update { it.copy(isTracking = false, isPaused = false, isSimulating = false) }
    }

    fun startGpsSimulation() {
        stopTracking()
        _sessionState.value = WorkoutSessionState(isTracking = true, isPaused = false, isSimulating = true)
        startTimer()

        simulationJob = managerScope.launch {
            val startPoint = _currentDeviceLocation.value ?: Pair(-6.175392, 106.827153)
            var currentLat = startPoint.first
            var currentLng = startPoint.second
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
