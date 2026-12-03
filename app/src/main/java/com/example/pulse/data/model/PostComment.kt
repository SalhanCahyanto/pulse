package com.example.pulse.data.model

data class PostComment(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoBase64: String = "",
    val text: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
