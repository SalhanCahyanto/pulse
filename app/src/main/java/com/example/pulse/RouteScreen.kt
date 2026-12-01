package com.example.pulse

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.data.sensor.WorkoutSessionState
import com.example.pulse.ui.theme.DarkCard
import com.example.pulse.ui.theme.LimeGreen
import com.example.pulse.ui.theme.TextGray

@Composable
fun GpsRouteScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val workoutSession = uiState.workoutSession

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
        // 1. LATAR BELAKANG: PETA CANVAS DARK MODE INTERAKTIF REAL-TIME
        InteractiveDarkMapCanvas(
            routePoints = workoutSession.routePoints,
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
fun InteractiveDarkMapCanvas(
    routePoints: List<Pair<Double, Double>>,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = 22f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseRadius"
    )

    Box(
        modifier = modifier.background(Color(0xFF191C24))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Background Grid Streets Styling
            val gridColor = Color.White.copy(alpha = 0.04f)
            val streetColor = Color(0xFF2A2E3B)

            // Draw pseudo street blocks
            drawRoundRect(streetColor, Offset(w * 0.1f, h * 0.15f), androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.25f), androidx.compose.ui.geometry.CornerRadius(24f, 24f))
            drawRoundRect(streetColor, Offset(w * 0.55f, h * 0.15f), androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.25f), androidx.compose.ui.geometry.CornerRadius(24f, 24f))
            drawRoundRect(streetColor, Offset(w * 0.1f, h * 0.5f), androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.35f), androidx.compose.ui.geometry.CornerRadius(24f, 24f))
            drawRoundRect(streetColor, Offset(w * 0.55f, h * 0.5f), androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.35f), androidx.compose.ui.geometry.CornerRadius(24f, 24f))

            if (routePoints.size > 1) {
                val lats = routePoints.map { it.first }
                val lngs = routePoints.map { it.second }
                val minLat = lats.minOrNull() ?: -6.175
                val maxLat = lats.maxOrNull() ?: -6.174
                val minLng = lngs.minOrNull() ?: 106.827
                val maxLng = lngs.maxOrNull() ?: 106.828

                val latRange = (maxLat - minLat).coerceAtLeast(0.0001)
                val lngRange = (maxLng - minLng).coerceAtLeast(0.0001)

                val margin = 80f
                val drawW = w - (margin * 2)
                val drawH = h - (margin * 2) - 150f

                val path = Path()
                routePoints.forEachIndexed { idx, pt ->
                    val x = margin + ((pt.second - minLng) / lngRange * drawW).toFloat()
                    val y = margin + (drawH - ((pt.first - minLat) / latRange * drawH)).toFloat()

                    if (idx == 0) {
                        path.moveTo(x, y)
                    } else {
                        path.lineTo(x, y)
                    }
                }

                // Draw Polyline Route
                drawPath(
                    path = path,
                    color = LimeGreen,
                    style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Start Marker
                val startPt = routePoints.first()
                val startX = margin + ((startPt.second - minLng) / lngRange * drawW).toFloat()
                val startY = margin + (drawH - ((startPt.first - minLat) / latRange * drawH)).toFloat()
                drawCircle(color = LimeGreen, radius = 12f, center = Offset(startX, startY))
                drawCircle(color = Color.Black, radius = 5f, center = Offset(startX, startY))

                // End / Current Marker
                val endPt = routePoints.last()
                val endX = margin + ((endPt.second - minLng) / lngRange * drawW).toFloat()
                val endY = margin + (drawH - ((endPt.first - minLat) / latRange * drawH)).toFloat()
                drawCircle(color = LimeGreen.copy(alpha = 0.35f), radius = pulseRadius, center = Offset(endX, endY))
                drawCircle(color = LimeGreen, radius = 10f, center = Offset(endX, endY))
                drawCircle(color = Color.White, radius = 4f, center = Offset(endX, endY))
            }
        }

        if (routePoints.isEmpty()) {
            Text(
                text = "GPS READY • TAP START OR SIMULASI GPS",
                color = LimeGreen.copy(alpha = 0.8f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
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
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkCard)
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
