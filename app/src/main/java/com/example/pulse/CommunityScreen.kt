package com.example.pulse

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.data.model.CommunityPost
import com.example.pulse.data.repository.CommunityRepository
import com.example.pulse.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityFeedScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val repository = remember { CommunityRepository() }
    var posts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        repository.getCommunityPostsFlow().collect { remotePosts ->
            posts = if (remotePosts.isNotEmpty()) remotePosts else listOf(
                CommunityPost(
                    id = "1",
                    authorName = "Sarah Jenkins",
                    content = "Just crushed my morning run! New personal best on the river path today. Consistency is starting to pay off 💪",
                    distanceText = "8.4 km",
                    paceText = "5'12\" /km",
                    caloriesText = "540 kcal",
                    likedBy = listOf("sample_user"),
                    commentsCount = 8,
                    createdAt = System.currentTimeMillis() - 7200000
                ),
                CommunityPost(
                    id = "2",
                    authorName = "Marcus Vance",
                    content = "Evening yoga and mobility session complete. Feeling refreshed, aligned, and ready to attack the week ahead 🧘",
                    distanceText = "45 min",
                    paceText = "112 bpm",
                    caloriesText = "180 kcal",
                    likedBy = emptyList(),
                    commentsCount = 4,
                    createdAt = System.currentTimeMillis() - 18000000
                )
            )
        }
    }

    // Filter postingan berdasarkan query pencarian
    val filteredPosts = remember(posts, searchQuery) {
        if (searchQuery.isBlank()) posts
        else posts.filter {
            it.authorName.contains(searchQuery, ignoreCase = true) ||
            it.content.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .pointerInput(Unit) {
                var isEdgeDrag = false
                var accumulatedDrag = 0f
                var hasPopped = false

                detectDragGestures(
                    onDragStart = { offset ->
                        isEdgeDrag = offset.x < 100f
                        accumulatedDrag = 0f
                        hasPopped = false
                    },
                    onDrag = { _, dragAmount ->
                        if (isEdgeDrag && !hasPopped && dragAmount.x > 0) {
                            accumulatedDrag += dragAmount.x
                            if (accumulatedDrag > 150f) {
                                navController.popBackStack()
                                hasPopped = true
                            }
                        }
                    }
                )
            }
    ) {
        LazyColumn(
            contentPadding = PaddingValues(top = 32.dp, bottom = 80.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TopHeader(
                    isSearching = isSearching,
                    searchQuery = searchQuery,
                    onSearchToggle = { isSearching = !isSearching },
                    onSearchQueryChange = { searchQuery = it },
                    onNotificationsClick = { showNotificationsSheet = true }
                )
            }

            items(filteredPosts.size) { index ->
                val post = filteredPosts[index]
                PostCard(
                    post = post,
                    onClick = { navController.navigate("post_detail") },
                    onDeletePost = {
                        viewModel.deleteCommunityPost(post.id)
                    },
                    onLikeToggle = { isLiked ->
                        viewModel.toggleLikePost(post.id, isLiked)
                    }
                )
            }
        }

        // Dialog Notifications Sheet
        if (showNotificationsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showNotificationsSheet = false },
                containerColor = LightBackground
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .navigationBarsPadding()
                ) {
                    Text(
                        text = "Aktivitas & Notifikasi",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = DarkCard
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val notifications = listOf(
                        "Sarah Jenkins disukai postingan rute lari Anda." to "10m ago",
                        "Marcus Vance mengomentari pencapaian target Anda." to "1h ago",
                        "Selamat! Anda berhasil membuka 7-Day Warrior Badge 🎉" to "1d ago"
                    )

                    notifications.forEach { (text, time) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(LimeGreen, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_bell),
                                    contentDescription = null,
                                    tint = DarkCard,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = DarkCard)
                                Text(time, fontSize = 12.sp, color = TextGray)
                            }
                        }
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                    }
                }
            }
        }

        // Overlay Navigation & FAB
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            FloatingActionButton(
                onClick = { navController.navigate("route_screen") },
                containerColor = LimeGreen,
                contentColor = Color.Black,
                shape = CircleShape
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_plus),
                    contentDescription = "Add Post"
                )
            }
        }
    }
}

@Composable
fun TopHeader(
    isSearching: Boolean = false,
    searchQuery: String = "",
    onSearchToggle: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onNotificationsClick: () -> Unit = {}
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Community",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.Black
                )
                Text(
                    text = "ACTIVE NOW • 1,248 ONLINE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextGray,
                    letterSpacing = 0.5.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onSearchToggle,
                    modifier = Modifier
                        .background(if (isSearching) Color.Black else LimeGreen, CircleShape)
                        .size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_search),
                        contentDescription = "Search",
                        tint = if (isSearching) LimeGreen else Color.Black
                    )
                }
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier
                        .background(LimeGreen, CircleShape)
                        .size(40.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_bell),
                        contentDescription = "Notifications",
                        tint = Color.Black
                    )
                }
            }
        }

        if (isSearching) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari berdasarkan nama atau konten...", color = TextGray) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DarkCard,
                    unfocusedBorderColor = Color.LightGray
                ),
                singleLine = true
            )
        }
    }
}

@Composable
fun PostCard(
    post: CommunityPost,
    onClick: () -> Unit = {},
    onDeletePost: () -> Unit = {},
    onLikeToggle: (Boolean) -> Unit = {}
) {
    var isLiked by remember(post) { mutableStateOf(post.likedBy.isNotEmpty()) }
    var likesCount by remember(post) { mutableIntStateOf(post.likedBy.size) }
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    val formattedTime = remember(post.createdAt) {
        val diff = System.currentTimeMillis() - post.createdAt
        val hours = diff / (1000 * 60 * 60)
        if (hours < 1) "Just now" else "${hours}h ago"
    }

    val metrics = remember(post) {
        listOf(
            MetricData(R.drawable.ic_map_pin, post.distanceText.ifBlank { "0.0 km" }, "DISTANCE"),
            MetricData(R.drawable.ic_clock, post.paceText.ifBlank { "0'00\" /km" }, "PACE"),
            MetricData(R.drawable.ic_zap, post.caloriesText.ifBlank { "0 kcal" }, "CALORIES")
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = LimeGreen)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header: User Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = post.authorName.ifBlank { "Anonymous Runner" }, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Black)
                    Text(text = formattedTime, fontSize = 12.sp, color = TextGray)
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_pencil_line),
                            contentDescription = "Menu Options",
                            tint = Color.Black
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Bagikan Postingan") },
                            onClick = {
                                showMenu = false
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "🏃‍♂️ SORA Workout Update from ${post.authorName}:\n\n" +
                                        "\"${post.content}\"\n\n" +
                                        "📊 Distance: ${post.distanceText} | Pace: ${post.paceText} | Calories: ${post.caloriesText}\n\n" +
                                        "Track your fitness rhythm with SORA! 🚀"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Workout Post"))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Hapus Postingan", color = Color(0xFFE53935), fontWeight = FontWeight.Bold) },
                            onClick = {
                                showMenu = false
                                showDeleteDialog = true
                            }
                        )
                    }
                }
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Hapus Postingan Komunitas", fontWeight = FontWeight.Bold, color = DarkCard) },
                    text = { Text("Apakah Anda yakin ingin menghapus postingan ini dari Firebase & Feed?", color = DarkCard) },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteDialog = false
                                onDeletePost()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935), contentColor = Color.White)
                        ) {
                            Text("Hapus")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Batal", color = TextGray)
                        }
                    },
                    containerColor = LightBackground
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = post.content,
                color = Color.Black,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Metrics Box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkCard, RoundedCornerShape(16.dp))
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                metrics.forEach { metric ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = metric.icon),
                            contentDescription = null,
                            tint = LimeGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = metric.value,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = metric.label,
                                color = TextGray,
                                fontSize = 9.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer: Actions
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionChip(
                    iconRes = R.drawable.ic_fire,
                    text = likesCount.toString(),
                    isSelected = isLiked,
                    onClick = {
                        isLiked = !isLiked
                        if (isLiked) likesCount++ else likesCount = (likesCount - 1).coerceAtLeast(0)
                        onLikeToggle(isLiked)
                    }
                )
                ActionChip(
                    iconRes = R.drawable.ic_massage,
                    text = post.commentsCount.toString(),
                    isSelected = false,
                    onClick = { onClick() }
                )
            }
        }
    }
}

@Composable
fun ActionChip(
    @DrawableRes iconRes: Int,
    text: String,
    isSelected: Boolean = false,
    onClick: () -> Unit = {}
) {
    val bgColor = if (isSelected) Color.Black else DarkCard
    val iconTint = if (isSelected) LimeGreen else TextGray

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

data class MetricData(
    @param:DrawableRes val icon: Int,
    val value: String,
    val label: String
)
