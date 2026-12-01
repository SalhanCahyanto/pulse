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
import androidx.navigation.NavController
import com.example.pulse.data.model.CommunityPost
import com.example.pulse.data.repository.CommunityRepository
import com.example.pulse.ui.theme.DarkCard
import com.example.pulse.ui.theme.LightBackground
import com.example.pulse.ui.theme.LimeGreen
import com.example.pulse.ui.theme.TextGray
import kotlinx.coroutines.launch

@Composable
fun ShareRouteScreen(navController: NavController) {
    var caption by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val repository = remember { CommunityRepository() }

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
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_left),
                contentDescription = "Back",
                tint = DarkCard,
                modifier = Modifier
                    .size(28.dp)
                    .clickable { navController.popBackStack() }
                    .padding(4.dp)
            )

            Text(
                text = "New Post",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = DarkCard
            )

            val coroutineScope = rememberCoroutineScope()
            Text(
                text = "Share",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = LimeGreen,
                modifier = Modifier.clickable {
                    coroutineScope.launch {
                        val newPost = CommunityPost(
                            authorName = "Naip",
                            content = caption.ifBlank { "Just finished my workout! Feeling great 💪" },
                            distanceText = "5.2 km",
                            paceText = "5'15\" /km",
                            caloriesText = "320 kcal",
                            createdAt = System.currentTimeMillis()
                        )
                        repository.createCommunityPost(newPost)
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
                        .background(Color.Gray)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_user),
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.Center),
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = "Naip", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DarkCard)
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
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = Path().apply {
                        moveTo(size.width * 0.2f, size.height * 0.7f)
                        cubicTo(
                            size.width * 0.35f, size.height * 0.3f,
                            size.width * 0.5f, size.height * 0.8f,
                            size.width * 0.8f, size.height * 0.2f
                        )
                    }

                    drawPath(
                        path = path,
                        color = LimeGreen,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    drawCircle(color = LimeGreen, radius = 8.dp.toPx(), center = Offset(size.width * 0.2f, size.height * 0.7f))
                    drawCircle(color = Color.Red, radius = 8.dp.toPx(), center = Offset(size.width * 0.8f, size.height * 0.2f))
                }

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
                        Text("5.2 km", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PACE", color = TextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("5'15\"", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CALORIES", color = TextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("320 kcal", color = LimeGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
