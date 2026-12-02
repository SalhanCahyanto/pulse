package com.example.pulse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.data.sensor.WorkoutSessionState
import com.example.pulse.ui.theme.DarkCard
import com.example.pulse.ui.theme.LimeGreen
import com.example.pulse.ui.theme.TextGray
import com.example.pulse.util.OsmConfigHelper
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@Composable
fun GpsRouteScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val workoutSession = uiState.workoutSession
    val currentDeviceLocation by viewModel.currentDeviceLocation.collectAsState()

    val locationPermissionsToRequest = remember {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    var isLocationPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        isLocationPermissionGranted = fineGranted || coarseGranted
        if (isLocationPermissionGranted) {
            viewModel.fetchInitialLocation()
        }
    }

    LaunchedEffect(Unit) {
        if (!isLocationPermissionGranted) {
            locationPermissionLauncher.launch(locationPermissionsToRequest)
        } else {
            viewModel.fetchInitialLocation()
        }
    }

    var offsetY by remember { mutableFloatStateOf(0f) }
    val minOffset = -220f
    val maxOffset = 280f

    val animatedOffsetY by animateFloatAsState(
        targetValue = offsetY,
        animationSpec = spring(stiffness = 300f),
        label = "sheetOffsetAnimation"
    )

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. LATAR BELAKANG: PETA JALAN ASLI ESRI WORLD STREET MAP (OSMDROID)
        OsmRouteMapView(
            routePoints = workoutSession.routePoints,
            currentDeviceLocation = currentDeviceLocation,
            isLocationPermissionGranted = isLocationPermissionGranted,
            modifier = Modifier.fillMaxSize()
        )

        // UI Tombol Back di pojok kiri atas
        IconButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 16.dp, start = 20.dp)
                .size(44.dp)
                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_left),
                contentDescription = "Back",
                tint = Color.White
            )
        }

        // Tampilan Peringatan Izin Lokasi jika belum diaktifkan
        if (!isLocationPermissionGranted) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 16.dp, start = 80.dp, end = 20.dp)
                    .clickable { locationPermissionLauncher.launch(locationPermissionsToRequest) },
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_map_pin),
                        contentDescription = null,
                        tint = LimeGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Izin lokasi belum diberikan. Ketuk untuk mengaktifkan.",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. PANEL BAWAH (ACTIVE SESSION SHEET) YANG BISA DIGESER
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = animatedOffsetY.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            offsetY = when {
                                offsetY < -100f -> minOffset
                                offsetY > 120f -> maxOffset
                                else -> 0f
                            }
                        }
                    ) { _, dragAmount ->
                        offsetY = (offsetY + dragAmount).coerceIn(minOffset, maxOffset)
                    }
                }
        ) {
            ActiveSessionSheet(
                sessionState = workoutSession,
                onToggleMinimize = {
                    offsetY = if (offsetY > 100f) 0f else maxOffset
                },
                onStartClick = { viewModel.startGpsTracking() },
                onSimulateClick = { viewModel.startGpsSimulation() },
                onPauseClick = { viewModel.pauseGpsTracking() },
                onResumeClick = { viewModel.resumeGpsTracking() },
                onFinishShareClick = {
                    viewModel.finishAndSaveWorkoutSession()
                    navController.navigate("share_route")
                }
            )
        }
    }
}

@Composable
fun OsmRouteMapView(
    routePoints: List<Pair<Double, Double>>,
    currentDeviceLocation: Pair<Double, Double>? = null,
    isLocationPermissionGranted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        OsmConfigHelper.initOsmdroid(context)
    }

    val mapView = remember {
        OsmConfigHelper.initOsmdroid(context)
        MapView(context).apply {
            setTileSource(OsmConfigHelper.EsriWorldStreetMapTileSource)
            setMultiTouchControls(true)
            try {
                tileProvider.clearTileCache()
            } catch (_: Exception) {}
            controller.setZoom(17.5)
        }
    }

    val myLocationOverlay = remember(mapView) {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply {
            if (isLocationPermissionGranted) {
                enableMyLocation()
            }
        }
    }

    DisposableEffect(isLocationPermissionGranted, myLocationOverlay) {
        if (isLocationPermissionGranted) {
            myLocationOverlay.enableMyLocation()
        } else {
            myLocationOverlay.disableMyLocation()
        }
        onDispose {}
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    if (isLocationPermissionGranted) myLocationOverlay.enableMyLocation()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    mapView.onPause()
                    myLocationOverlay.disableMyLocation()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(currentDeviceLocation, routePoints) {
        val geoPoints = routePoints.map { GeoPoint(it.first, it.second) }
        if (geoPoints.isNotEmpty()) {
            mapView.controller.animateTo(geoPoints.last())
        } else if (currentDeviceLocation != null) {
            val devicePoint = GeoPoint(currentDeviceLocation.first, currentDeviceLocation.second)
            mapView.controller.animateTo(devicePoint)
        } else {
            val defaultPoint = GeoPoint(-6.175392, 106.827153)
            mapView.controller.setCenter(defaultPoint)
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map ->
                map.overlays.clear()

                if (isLocationPermissionGranted && !map.overlays.contains(myLocationOverlay)) {
                    map.overlays.add(myLocationOverlay)
                }

                val geoPoints = routePoints.map { GeoPoint(it.first, it.second) }

                if (geoPoints.isNotEmpty()) {
                    val polyline = Polyline(map).apply {
                        outlinePaint.color = android.graphics.Color.parseColor("#C3FF36") // LimeGreen
                        outlinePaint.strokeWidth = 14f
                        outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                        outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                        setPoints(geoPoints)
                    }
                    map.overlays.add(polyline)

                    val startMarker = Marker(map).apply {
                        position = geoPoints.first()
                        title = "Start Point"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(startMarker)

                    val currentMarker = Marker(map).apply {
                        position = geoPoints.last()
                        title = "Current Position"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(currentMarker)
                } else if (currentDeviceLocation != null) {
                    val devicePoint = GeoPoint(currentDeviceLocation.first, currentDeviceLocation.second)
                    map.controller.setCenter(devicePoint)
                } else {
                    val defaultPoint = GeoPoint(-6.175392, 106.827153)
                    map.controller.setCenter(defaultPoint)
                }

                map.invalidate()
            }
        )

        if (routePoints.isEmpty()) {
            Text(
                text = "GPS READY • TAP START OR SIMULASI GPS",
                color = LimeGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(DarkCard.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun ActiveSessionSheet(
    sessionState: WorkoutSessionState,
    onToggleMinimize: () -> Unit,
    onStartClick: () -> Unit,
    onSimulateClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onFinishShareClick: () -> Unit
) {
    val durationFormatted = remember(sessionState.durationSeconds) {
        val hrs = sessionState.durationSeconds / 3600
        val mins = (sessionState.durationSeconds % 3600) / 60
        val secs = sessionState.durationSeconds % 60
        if (hrs > 0) String.format("%02d:%02d:%02d", hrs, mins, secs)
        else String.format("%02d:%02d", mins, secs)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        colors = CardDefaults.cardColors(containerColor = LimeGreen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleMinimize() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.25f))
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleMinimize() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (sessionState.isTracking) "ACTIVE SESSION ($durationFormatted)" else "WORKOUT SESSION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black.copy(alpha = 0.6f),
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Outdoor Walking",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(if (sessionState.isTracking) Color(0xFF10B981) else Color.Gray, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (sessionState.isTracking) "LIVE" else "READY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    iconRes = R.drawable.ic_map_pin,
                    label = "Distance",
                    value = "${sessionState.distanceKm} km"
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    iconRes = R.drawable.ic_fire,
                    label = "Calories",
                    value = "${sessionState.caloriesKcal} kcal"
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    iconRes = R.drawable.ic_footprints,
                    label = "Steps",
                    value = "%,d".format(sessionState.stepsCount)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Control Action Buttons
            if (!sessionState.isTracking) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onStartClick,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCard, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start GPS", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onSimulateClick,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(contentColor = DarkCard)
                    ) {
                        Text("Simulasi GPS 🚀", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (sessionState.isPaused) {
                        Button(
                            onClick = onResumeClick,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(25.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color.White)
                        ) {
                            Text("Resume", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onPauseClick,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(25.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935), contentColor = Color.White)
                        ) {
                            Text("Pause", fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onFinishShareClick,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCard, contentColor = Color.White)
                    ) {
                        Icon(painterResource(id = R.drawable.ic_route), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Finish & Share", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    @androidx.annotation.DrawableRes iconRes: Int,
    label: String,
    value: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = TextGray,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
