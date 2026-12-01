package com.example.pulse.data.model

data class CommunityPost(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val content: String = "",
    val distanceText: String = "",
    val paceText: String = "",
    val caloriesText: String = "",
    val stepsCount: Int = 0,
    val routePoints: List<Map<String, Double>> = emptyList(),
    val likedBy: List<String> = emptyList(),
    val commentsCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
