package com.example.pulse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.data.model.CommunityPost
import com.example.pulse.data.model.PostComment
import com.example.pulse.ui.theme.DarkCard
import com.example.pulse.ui.theme.LimeGreen
import com.example.pulse.ui.theme.TextGray
import kotlinx.coroutines.launch

@Composable
fun PostDetailScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel(),
    postId: String = ""
) {
    val uiState by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var post by remember(uiState.communityPosts, postId) {
        mutableStateOf(uiState.communityPosts.find { it.id == postId } ?: CommunityPost(
            id = postId,
            authorName = "Sarah Jenkins",
            content = "Just crushed my morning run! New personal best on the river path today. Consistency is starting to pay off 💪",
            distanceText = "8.4 km",
            paceText = "5'12\" /km",
            caloriesText = "540 kcal",
            likedBy = listOf("sample_user"),
            commentsCount = 3
        ))
    }

    var isLiked by remember(post.likedBy, uiState.uid) {
        mutableStateOf(post.likedBy.contains(uiState.uid))
    }
    var likesCount by remember(post.likedBy) { mutableIntStateOf(post.likedBy.size) }

    var commentText by remember { mutableStateOf("") }
    var commentsList by remember { mutableStateOf<List<PostComment>>(emptyList()) }

    LaunchedEffect(postId) {
        if (postId.isNotBlank()) {
            val fetchedPost = viewModel.communityRepository.getPostById(postId)
            if (fetchedPost != null) {
                post = fetchedPost
                isLiked = fetchedPost.likedBy.contains(uiState.uid)
                likesCount = fetchedPost.likedBy.size
            }
            viewModel.communityRepository.getCommentsFlow(postId).collect { comments ->
                commentsList = comments
            }
        }
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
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
                    text = "Post",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = DarkCard
                )

                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = "Options",
                    tint = DarkCard,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = Color(0xFFF3F4F6))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .background(Color(0xFFF3F4F6), RoundedCornerShape(32.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (commentText.isEmpty()) {
                            Text(
                                text = "Write a comment...",
                                color = TextGray,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            textStyle = TextStyle(color = DarkCard, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 4
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(LimeGreen, CircleShape)
                            .clip(CircleShape)
                            .clickable {
                                if (commentText.isNotBlank()) {
                                    val textToSend = commentText
                                    commentText = ""
                                    coroutineScope.launch {
                                        val newComment = PostComment(
                                            authorId = uiState.uid,
                                            authorName = uiState.fullName,
                                            text = textToSend,
                                            createdAt = System.currentTimeMillis()
                                        )
                                        viewModel.communityRepository.addComment(post.id, newComment)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Send",
                            tint = DarkCard,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                    Column {
                        Text(post.authorName.ifBlank { "Anonymous Runner" }, fontWeight = FontWeight.Bold, color = DarkCard, fontSize = 16.sp)
                        Text("Just now", color = TextGray, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = post.content,
                    color = DarkCard,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                val convertedRoutePoints = remember(post.routePoints) {
                    post.routePoints.mapNotNull { pt ->
                        val lat = pt["lat"]
                        val lng = pt["lng"]
                        if (lat != null && lng != null) Pair(lat, lng) else null
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DarkCard)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        InteractiveDarkMapCanvas(
                            routePoints = convertedRoutePoints,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(id = R.drawable.ic_map_pin), contentDescription = null, tint = LimeGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(post.distanceText.ifBlank { "0.0 km" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("DISTANCE", color = TextGray, fontSize = 9.sp, letterSpacing = 0.5.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(id = R.drawable.ic_clock), contentDescription = null, tint = LimeGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(post.paceText.ifBlank { "0'00\" /km" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("PACE", color = TextGray, fontSize = 9.sp, letterSpacing = 0.5.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(id = R.drawable.ic_zap), contentDescription = null, tint = LimeGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(post.caloriesText.ifBlank { "0 kcal" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("CALORIES", color = TextGray, fontSize = 9.sp, letterSpacing = 0.5.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isLiked) LimeGreen else Color(0xFFF3F4F6))
                            .clickable {
                                isLiked = !isLiked
                                if (isLiked) likesCount++ else likesCount = (likesCount - 1).coerceAtLeast(0)
                                viewModel.toggleLikePost(post.id, isLiked)
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_fire),
                            contentDescription = "Like",
                            tint = DarkCard,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Like", fontWeight = FontWeight.Medium, color = DarkCard, fontSize = 14.sp)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFFF3F4F6))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_massage),
                            contentDescription = "Comment",
                            tint = DarkCard,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Comment", fontWeight = FontWeight.Medium, color = DarkCard, fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row {
                    Text(likesCount.toString(), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DarkCard)
                    Text(" Likes  •  ", fontSize = 12.sp, color = TextGray)
                    Text("${commentsList.size}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextGray)
                    Text(" Comments", fontSize = 12.sp, color = TextGray)
                }

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(color = Color(0xFFF3F4F6))
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                Text("Comments (${commentsList.size})", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = DarkCard)
                Spacer(modifier = Modifier.height(16.dp))
            }

            items(commentsList.size) { index ->
                val comment = commentsList[index]
                val isOwnComment = comment.authorId == uiState.uid
                CommentItem(
                    name = comment.authorName.ifBlank { "User" },
                    time = "Just now",
                    text = comment.text,
                    initial = comment.authorName.take(1).uppercase().ifBlank { "U" },
                    isOwnComment = isOwnComment,
                    onDelete = {
                        viewModel.deleteComment(post.id, comment.id)
                    }
                )
            }
        }
    }
}

@Composable
fun CommentItem(
    name: String,
    time: String,
    text: String,
    initial: String,
    isOwnComment: Boolean = false,
    onDelete: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(Color(0xFFF3F4F6), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(initial, fontWeight = FontWeight.Bold, color = DarkCard)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DarkCard)
                Spacer(modifier = Modifier.weight(1f))
                Text(time, fontSize = 12.sp, color = TextGray)
                if (isOwnComment) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Comment",
                        tint = Color(0xFFE53935),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onDelete() }
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text, fontSize = 14.sp, color = DarkCard)
        }
    }
}
