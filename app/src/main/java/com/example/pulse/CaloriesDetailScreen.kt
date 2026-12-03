package com.example.pulse

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.ui.theme.*
import com.example.pulse.util.StatChartItem
import com.example.pulse.util.StatsAggregator

@Composable
fun CaloriesDetailScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf("Week") }

    val todayAct = remember(uiState.allActivities) {
         uiState.allActivities.find { it.dateKey.isNotEmpty() }
    }

    val chartItems = remember(selectedTab, uiState.allActivities, uiState.todayCaloriesKcal) {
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
                .padding(horizontal = 24.dp, vertical = 48.dp),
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
                    text = "Calories Details",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(end = 48.dp)
                )

                Spacer(modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.weight(0.5f))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(LimeGreen.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .background(LimeGreen.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_fire),
                            contentDescription = null,
                            tint = LimeGreen,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${uiState.todayCaloriesKcal}",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "/ ${uiState.dailyCalorieGoal} kcal",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextGray,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Calories Burned Today",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextGray
                )
            }
            
            Spacer(modifier = Modifier.weight(0.5f))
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
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(24.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val tabs = listOf("Day", "Week", "Month", "Year")
                    tabs.forEach { tab ->
                        val isSelected = selectedTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) LimeGreen else Color.Transparent)
                                .clickable { selectedTab = tab }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) DarkBackground else TextGray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                CaloriesOverviewContent(
                    title = headerTitle,
                    subtitle = "Avg: %,d kcal / day".format(summary.avgCaloriesKcal),
                    items = chartItems
                )

                Spacer(modifier = Modifier.height(32.dp))
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(20.dp))
                        .padding(vertical = 16.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hours = uiState.todayActiveMinutes / 60
                    val mins = uiState.todayActiveMinutes % 60
                    val activeTimeStr = String.format("%02d:%02d", hours, mins)

                    BottomMetricItem(
                        iconRes = R.drawable.ic_clock,
                        label = "BURNING TIME",
                        value = activeTimeStr
                    )
                    VerticalDivider(
                        modifier = Modifier.height(32.dp),
                        color = Color.LightGray
                    )
                    BottomMetricItem(
                        iconRes = R.drawable.ic_chart_line,
                        label = "ACTIVE KCAL",
                        value = "${uiState.todayCaloriesKcal} kcal"
                    )
                    VerticalDivider(
                        modifier = Modifier.height(32.dp),
                        color = Color.LightGray
                    )
                    BottomMetricItem(
                        iconRes = R.drawable.ic_fire,
                        label = "RESTING KCAL",
                        value = "${uiState.restingCaloriesKcal} kcal"
                    )
                }
            }
        }
    }
}

@Composable
fun CaloriesOverviewContent(
    title: String,
    subtitle: String,
    items: List<StatChartItem>
) {
    val maxKcal = remember(items) { (items.maxOfOrNull { it.caloriesKcal } ?: 1).coerceAtLeast(1) }
    var selectedLabel by remember(items) { mutableStateOf(items.firstOrNull { it.isHighlighted }?.label ?: "") }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextGray,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            itemsIndexed(items) { _, item ->
                val isSelected = item.label == selectedLabel || item.isHighlighted
                val ratio = (item.caloriesKcal.toFloat() / maxKcal.toFloat()).coerceIn(0.05f, 1f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(42.dp)
                        .clickable { selectedLabel = item.label }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .fillMaxHeight(ratio * 0.75f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) LimeGreen else LimeGreen.copy(alpha = 0.4f))
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) DarkBackground else TextGray,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun BottomMetricItem(
    @DrawableRes iconRes: Int,
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = TextGray,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextGray,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = DarkBackground,
            fontWeight = FontWeight.Bold
        )
    }
}
