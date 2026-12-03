package com.example.pulse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Halaman Utama Dashboard Kebugaran
@Composable
fun FitnessDashboardScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshSensorAndSync()
        com.example.pulse.data.sensor.StepTrackingService.startService(context)
    }

    // Container utama yang memungkinkan tumpukan elemen (overlay)
    Box(modifier = Modifier.fillMaxSize()) {
        // Scaffold memberikan struktur dasar layar termasuk Bottom Navigation
        Scaffold(
            bottomBar = {
                CustomBottomNavigation(
                    onNavigateInsight = {
                        navController.navigate("insight") {
                            popUpTo("home") { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onNavigateProfile = {
                        navController.navigate("profile") {
                            popUpTo("home") { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            },
            containerColor = LightBackground
        ) { paddingValues ->
            // Konten utama dashboard yang bisa di-scroll
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(32.dp))
                HeaderSection(uiState = uiState)
                Spacer(modifier = Modifier.height(32.dp))
                CircularProgressSection(
                    navController = navController,
                    uiState = uiState,
                    onSimulateStep = { viewModel.addSimulatedSteps(500) }
                )
                Spacer(modifier = Modifier.height(24.dp))
                MetricsSection(navController = navController, uiState = uiState)
                Spacer(modifier = Modifier.height(24.dp))
                CommunitySection(navController = navController, uiState = uiState)
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
        
        // Komponen tombol streak melayang (floating) yang bisa digeser
        DraggableStreakButton(streak = uiState.streakDays) {
            navController.navigate("streak_milestone")
        }
    }
}

// UI Bagian Header (Menampilkan tanggal dinamis, sapaan, dan ikon)
@Composable
fun HeaderSection(uiState: UserProfileUiState) {
    val todayDateFormatted = remember {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = todayDateFormatted, color = TextGray, fontSize = 14.sp)
            Text(text = "Keep moving, ${uiState.fullName}", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = DarkCard)
        }
    }
}

// UI Bagian Progress Lingkaran (Langkah Harian)
@Composable
fun CircularProgressSection(
    navController: NavController,
    uiState: UserProfileUiState,
    onSimulateStep: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center, 
            modifier = Modifier
                .size(220.dp)
                .clickable { navController.navigate("step_count_detail") }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = ProgressTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val currentSteps = uiState.todaySteps.toFloat()
                val goal = if (uiState.dailyStepGoal <= 0) 10000f else uiState.dailyStepGoal.toFloat()
                val sweep = (currentSteps / goal * 360f).coerceIn(0f, 360f)
                drawArc(
                    color = LimeGreen,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format("%,d", uiState.todaySteps).replace(',', '.'),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkCard
                )
                Text(text = "daily steps", fontSize = 16.sp, color = TextGray)
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .background(ProgressTrack, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    val percent = if (uiState.dailyStepGoal > 0) (uiState.todaySteps * 100 / uiState.dailyStepGoal) else 0
                    Text(
                        text = "$percent% OF ${String.format("%,d", uiState.dailyStepGoal).replace(',', '.')}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkCard
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            val stepsToGoal = (uiState.dailyStepGoal - uiState.todaySteps).coerceAtLeast(0)
            Text(
                text = "${String.format("%,d", stepsToGoal).replace(',', '.')} steps to reach today's goal",
                color = TextGray,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            // Tombol Simulasi (+500 langkah) untuk Presentasi/Demo
            Box(
                modifier = Modifier
                    .background(LimeGreen, shape = CircleShape)
                    .clip(CircleShape)
                    .clickable { onSimulateStep() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(text = "+500", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = DarkCard)
            }
        }
    }
}

// UI Bagian Metrik (Jarak dan Kalori)
@Composable
fun MetricsSection(navController: NavController, uiState: UserProfileUiState) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier
                .weight(1f)
                .height(140.dp)
                .clickable { navController.navigate("distance_detail") },
            colors = CardDefaults.cardColors(containerColor = LimeGreen),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(modifier = Modifier.size(40.dp).background(Color.Black.copy(alpha = 0.1f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Icon(painter = painterResource(id = R.drawable.ic_route), contentDescription = "Distance", tint = DarkCard, modifier = Modifier.size(20.dp))
                    }
                    Text("↗", fontWeight = FontWeight.Bold, color = DarkCard)
                }
                Column {
                    Text("${uiState.todayDistanceKm} km", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = DarkCard)
                    Text("Step Distance", fontSize = 14.sp, color = DarkCard.copy(alpha = 0.7f))
                }
            }
        }

        Card(
            modifier = Modifier
                .weight(1f)
                .height(140.dp)
                .clickable { navController.navigate("calories_detail") },
            colors = CardDefaults.cardColors(containerColor = LimeGreen),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(modifier = Modifier.size(40.dp).background(Color.Black.copy(alpha = 0.1f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Icon(painter = painterResource(id = R.drawable.ic_fire), contentDescription = "Calories", tint = DarkCard, modifier = Modifier.size(20.dp))
                    }
                    Text("↗", fontWeight = FontWeight.Bold, color = DarkCard)
                }
                Column {
                    Text("${uiState.todayCaloriesKcal} kcal", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = DarkCard)
                    Text("Calories", fontSize = 14.sp, color = DarkCard.copy(alpha = 0.7f))
                }
            }
        }
    }
}

// UI Bagian Komunitas (Pembaruan Terbaru dari Feed Firestore)
@Composable
fun CommunitySection(navController: NavController, uiState: UserProfileUiState) {
    val latestPost = uiState.latestCommunityPost

    Text(text = "Community", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = DarkCard)
    Spacer(modifier = Modifier.height(12.dp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { navController.navigate("community") },
        colors = CardDefaults.cardColors(containerColor = LimeGreen),
        shape = RoundedCornerShape(20.dp)
    ) {
        if (latestPost != null) {
            val formattedTime = remember(latestPost.createdAt) {
                val diff = System.currentTimeMillis() - latestPost.createdAt
                val hours = diff / (1000 * 60 * 60)
                if (hours < 1) "Just now" else "${hours}h ago"
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.example.pulse.ui.components.UserAvatar(
                        photoUri = null,
                        photoBase64 = latestPost.authorPhotoBase64,
                        name = latestPost.authorName,
                        size = 40.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(latestPost.authorName.ifBlank { "Anonymous Runner" }, fontWeight = FontWeight.Bold, color = DarkCard)
                        Text(formattedTime, fontSize = 12.sp, color = DarkCard.copy(alpha = 0.7f))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = latestPost.content,
                    color = DarkCard,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(id = R.drawable.ic_map_pin), contentDescription = null, tint = LimeGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(latestPost.distanceText.ifBlank { "0.0 km" }, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("DISTANCE", color = TextGray, fontSize = 10.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(id = R.drawable.ic_clock), contentDescription = null, tint = LimeGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(latestPost.paceText.ifBlank { "0'00\" /km" }, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("PACE", color = TextGray, fontSize = 10.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(id = R.drawable.ic_zap), contentDescription = null, tint = LimeGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(latestPost.caloriesText.ifBlank { "0 kcal" }, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("CALORIES", color = TextGray, fontSize = 10.sp)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    Box(modifier = Modifier.background(DarkCard, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(id = R.drawable.ic_fire), contentDescription = null, tint = TextGray, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${latestPost.likedBy.size}", color = TextGray, fontSize = 12.sp)
                        }
                    }
                    Box(modifier = Modifier.background(DarkCard, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(id = R.drawable.ic_massage), contentDescription = null, tint = TextGray, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${latestPost.commentsCount}", color = TextGray, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Belum Ada Postingan Komunitas",
                    fontWeight = FontWeight.Bold,
                    color = DarkCard,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Jadilah yang pertama berbagi rute & aktivitas Anda dengan komunitas SORA!",
                    color = DarkCard.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// UI Bagian Navigasi Bawah (Bottom Navigation)
@Composable
fun CustomBottomNavigation(
    onNavigateInsight: () -> Unit,
    onNavigateProfile: () -> Unit
) {
    Row(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
            .fillMaxWidth()
            .height(80.dp)
            .background(LimeGreen, shape = CircleShape)
            .border(1.dp, DarkCard, shape = CircleShape),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DashboardNavItem(
            iconRes = R.drawable.ic_book_open,
            label = "Insight",
            isSelected = false,
            onClick = onNavigateInsight
        )
        DashboardNavItem(
            iconRes = R.drawable.ic_house,
            label = "Home",
            isSelected = true,
            onClick = {}
        )
        DashboardNavItem(
            iconRes = R.drawable.ic_user,
            label = "Profile",
            isSelected = false,
            onClick = onNavigateProfile
        )
    }
}

@Composable
fun DashboardNavItem(iconRes: Int, label: String, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.clickable { onClick() }
    ) {
        val backgroundColor = if (isSelected) Color.White else Color.Transparent
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(backgroundColor, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = DarkCard,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DarkCard,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
