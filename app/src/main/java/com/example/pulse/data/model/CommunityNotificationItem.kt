package com.example.pulse.data.model

data class CommunityNotificationItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val postId: String = "",
    val message: String = "",
    val timeText: String = "Just now",
    val timestamp: Long = System.currentTimeMillis(),
    val isUnread: Boolean = true
)
