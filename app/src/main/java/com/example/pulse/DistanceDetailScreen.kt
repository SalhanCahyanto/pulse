package com.example.pulse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.data.sensor.FitnessCalculator
import com.example.pulse.ui.theme.*
import com.example.pulse.util.StatChartItem
import com.example.pulse.util.StatsAggregator

@Composable
fun DistanceDetailScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf("Week") }

    val todayAct = remember(uiState.allActivities) {
         uiState.allActivities.find { it.dateKey.isNotEmpty() }
    }

    val chartItems = remember(selectedTab, uiState.allActivities, uiState.todayDistanceKm) {
        when (selectedTab) {
            "Day" -> StatsAggregator.getDayData(todayAct, uiState.todaySteps, uiState.todayDistanceKm, uiState.todayCaloriesKcal)
            "Month" -> StatsAggregator.getMonthData(uiState.allActivities, uiState.todaySteps, uiState.todayDistanceKm, uiState.todayCaloriesKcal)
            "Year" -> StatsAggregator.getYearData(uiState.allActivities, uiState.todaySteps, uiState.todayDistanceKm, uiState.todayCaloriesKcal)
            else -> StatsAggregator.getWeekData(uiState.allActivities, uiState.todaySteps, uiState.todayDistanceKm, uiState.todayCaloriesKcal)
        }
    }

    val summary = remember(chartItems) {
        StatsAggregator.calculateSummary(chartItems)
    }

    val targetDistance = remember(uiState.dailyStepGoal, uiState.heightCm, uiState.gender) {
        val h = uiState.heightCm.toDoubleOrNull() ?: 175.0
        FitnessCalculator.calculateDistanceKm(uiState.dailyStepGoal, h, uiState.gender)
    }

    val headerTitle = if (selectedTab == "Day") "Daily Overview" else "${selectedTab}ly Overview"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(DarkCard, shape = CircleShape)
                        .clip(CircleShape)
                        .clickable { navController.popBackStack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_left),
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                Text(
                    text = "Distance Detail",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(end = 48.dp)
                )
                
                Spacer(modifier = Modifier.weight(1f))
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .aspectRatio(1f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    drawArc(
                        color = Color.Gray.copy(alpha = 0.3f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val safeTarget = if (targetDistance <= 0) 7.0 else targetDistance
                    val sweep = ((uiState.todayDistanceKm / safeTarget) * 270.0).toFloat().coerceIn(0f, 270f)
                    drawArc(
                        color = LimeGreen,
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(LimeGreen.copy(alpha = 0.2f), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(LimeGreen, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_map_pin),
                            contentDescription = "Map Pin",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Text(
                text = "${uiState.todayDistanceKm} km",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "TOTAL DISTANCE",
                style = MaterialTheme.typography.labelMedium,
                color = TextGray
            )
        }
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = LightBackground,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .padding(24.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, shape = RoundedCornerShape(24.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val tabs = listOf("Day", "Week", "Month", "Year")
                    tabs.forEach { tab ->
                        val isSelected = selectedTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    color = if (isSelected) LimeGreen else Color.Transparent,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { selectedTab = tab }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) DarkBackground else TextGray
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkBackground
                    )
                    Text(
                        text = "Avg: ${summary.avgDistanceKm} km / day",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextGray
                    )
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                DynamicChartSection(items = chartItems)
                
                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(20.dp))
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(20.dp))
                        .padding(vertical = 16.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatItem(
                        iconRes = R.drawable.ic_chart_line,
                        label = "AVERAGE",
                        value = "${summary.avgDistanceKm} Km"
                    )
                    VerticalDivider(
                        modifier = Modifier
                            .height(32.dp)
                            .width(1.dp),
                        color = Color.LightGray
                    )
                    StatItem(
                        iconRes = R.drawable.ic_arrow_up,
                        label = "HIGHEST",
                        value = "${summary.highestDistanceKm} Km"
                    )
                    VerticalDivider(
                        modifier = Modifier
                            .height(32.dp)
                            .width(1.dp),
                        color = Color.LightGray
                    )
                    StatItem(
                        iconRes = R.drawable.ic_arrow_down_right,
                        label = "LOWEST",
                        value = "${summary.lowestDistanceKm} Km"
                    )
                }
            }
        }
    }
}

@Composable
fun StatItem(iconRes: Int, label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = TextGray,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextGray,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DarkBackground
        )
    }
}

@Composable
fun DynamicChartSection(items: List<StatChartItem>, modifier: Modifier = Modifier) {
    val maxDist = remember(items) { (items.maxOfOrNull { it.distanceKm } ?: 1.0).coerceAtLeast(0.1) }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        items(items) { data ->
            val ratio = (data.distanceKm / maxDist).toFloat().coerceIn(0.05f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight(ratio * 0.75f)
                        .background(
                            color = if (data.isHighlighted) LimeGreen else LimeGreen.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                        )
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = data.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (data.isHighlighted) LimeGreen else TextGray,
                    fontWeight = if (data.isHighlighted) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
