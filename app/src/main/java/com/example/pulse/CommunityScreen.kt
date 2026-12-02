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
import com.example.pulse.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityFeedScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val posts = uiState.communityPosts

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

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
                    onlineUsersCount = uiState.onlineUsersCount,
                    unreadNotificationsCount = uiState.unreadNotificationsCount,
                    isSearching = isSearching,
                    searchQuery = searchQuery,
                    onSearchToggle = { isSearching = !isSearching },
                    onSearchQueryChange = { searchQuery = it },
                    onNotificationsClick = {
                        viewModel.markCommunityNotificationsAsRead()
                        showNotificationsSheet = true
                    }
                )
            }

            items(filteredPosts.size) { index ->
                val post = filteredPosts[index]
                PostCard(
                    post = post,
                    currentUserUid = uiState.uid,
                    onClick = { navController.navigate("post_detail/${post.id}") },
                    onDeletePost = { viewModel.deleteCommunityPost(post.id) },
                    onEditPost = { newContent -> viewModel.updatePostContent(post.id, newContent) },
                    onLikeToggle = { isLiked -> viewModel.toggleLikePost(post.id, isLiked) }
                )
            }
        }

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

                    if (uiState.communityNotifications.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada notifikasi interaksi",
                                color = TextGray,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        uiState.communityNotifications.forEach { notif ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showNotificationsSheet = false
                                        if (notif.postId.isNotBlank()) {
                                            navController.navigate("post_detail/${notif.postId}")
                                        }
                                    }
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
                                    Text(
                                        text = notif.message,
                                        fontWeight = if (notif.isUnread) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = DarkCard
                                    )
                                    Text(
                                        text = notif.timeText,
                                        fontSize = 12.sp,
                                        color = TextGray
                                    )
                                }
                            }
                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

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
    onlineUsersCount: Int = 1,
    unreadNotificationsCount: Int = 0,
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
                val formattedOnline = String.format(java.util.Locale.getDefault(), "%,d", onlineUsersCount).replace(',', '.')
                Text(
                    text = "ACTIVE NOW • $formattedOnline ONLINE",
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
                Box {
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
                    if (unreadNotificationsCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(Color(0xFFE53935), CircleShape)
                                .align(Alignment.TopEnd)
                        )
                    }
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
                    focusedTextColor = DarkCard,
                    unfocusedTextColor = DarkCard,
                    cursorColor = DarkCard,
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
    currentUserUid: String,
    onClick: () -> Unit = {},
    onDeletePost: () -> Unit = {},
    onEditPost: (String) -> Unit = {},
    onLikeToggle: (Boolean) -> Unit = {}
) {
    var isLiked by remember(post.likedBy, currentUserUid) {
        mutableStateOf(post.likedBy.contains(currentUserUid))
    }
    var likesCount by remember(post.likedBy) { mutableIntStateOf(post.likedBy.size) }

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editedCaption by remember(post.content) { mutableStateOf(post.content) }

    val isAuthor = remember(post.authorId, currentUserUid) {
        post.authorId == currentUserUid || post.authorId.isBlank()
    }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Gray),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = post.authorName.take(1).uppercase().ifBlank { "U" },
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp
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

                        if (isAuthor) {
                            DropdownMenuItem(
                                text = { Text("Edit Caption", color = DarkCard, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    showMenu = false
                                    showEditDialog = true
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
            }

            if (showEditDialog) {
                AlertDialog(
                    onDismissRequest = { showEditDialog = false },
                    title = { Text("Edit Caption Postingan", fontWeight = FontWeight.Bold, color = DarkCard) },
                    text = {
                        OutlinedTextField(
                            value = editedCaption,
                            onValueChange = { editedCaption = it },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DarkCard,
                                unfocusedTextColor = DarkCard,
                                cursorColor = DarkCard,
                                focusedBorderColor = LimeGreen,
                                unfocusedBorderColor = Color.LightGray
                            ),
                            singleLine = false
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showEditDialog = false
                                onEditPost(editedCaption)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LimeGreen, contentColor = DarkCard)
                        ) {
                            Text("Simpan", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showEditDialog = false }) {
                            Text("Batal", color = TextGray)
                        }
                    },
                    containerColor = LightBackground
                )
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
