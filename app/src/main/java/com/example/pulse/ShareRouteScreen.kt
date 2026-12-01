package com.example.pulse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.data.model.CommunityPost
import com.example.pulse.ui.theme.DarkCard
import com.example.pulse.ui.theme.LightBackground
import com.example.pulse.ui.theme.LimeGreen
import com.example.pulse.ui.theme.TextGray
import kotlinx.coroutines.launch

@Composable
fun ShareRouteScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val session = uiState.lastCompletedSession ?: uiState.workoutSession

    var caption by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    val distStr = "${session.distanceKm} km"
    val calStr = "${session.caloriesKcal} kcal"
    val paceStr = session.paceText
    val steps = session.stepsCount

    val routeMapList = remember(session.routePoints) {
        session.routePoints.map { mapOf("lat" to it.first, "lng" to it.second) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel",
                    tint = DarkCard
                )
            }

            Text(
                text = "New Post",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = DarkCard
            )

            Text(
                text = "Share",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = LimeGreen,
                modifier = Modifier.clickable {
                    coroutineScope.launch {
                        val newPost = CommunityPost(
                            authorId = uiState.uid,
                            authorName = uiState.fullName,
                            content = caption.ifBlank { "Just finished my workout! Feeling great 💪" },
                            distanceText = distStr,
                            paceText = paceStr,
                            caloriesText = calStr,
                            stepsCount = steps,
                            routePoints = routeMapList,
                            createdAt = System.currentTimeMillis()
                        )
                        viewModel.communityRepository.createCommunityPost(newPost)
                        navController.navigate("community") {
                            popUpTo("community") { inclusive = true }
                        }
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // User Header
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DarkCard),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.fullName.take(1).uppercase().ifBlank { "U" },
                        fontWeight = FontWeight.Bold,
                        color = LimeGreen,
                        fontSize = 20.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = uiState.fullName, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DarkCard)
                    Text(text = "Public Post", fontSize = 12.sp, color = TextGray)
                }
            }

            // Caption Text Input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp)
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .border(1.dp, Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                if (caption.isEmpty()) {
                    Text(
                        text = "Write a caption for your workout...",
                        color = TextGray,
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    textStyle = TextStyle(color = DarkCard, fontSize = 14.sp),
                    cursorBrush = SolidColor(LimeGreen),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Map Route Card Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(DarkCard)
            ) {
                InteractiveDarkMapCanvas(
                    routePoints = session.routePoints,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("ROUTE PREVIEW", color = LimeGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Workout Metrics Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCard)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("DISTANCE", color = TextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(distStr, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PACE", color = TextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(paceStr, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CALORIES", color = TextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(calStr, color = LimeGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
