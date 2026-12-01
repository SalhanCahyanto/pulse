package com.example.pulse.data.model

data class JournalNote(
    val id: String = "",
    val content: String = "",
    val wordCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)
