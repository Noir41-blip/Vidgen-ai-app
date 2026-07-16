package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "generated_videos")
data class GeneratedVideo(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val prompt: String,
    val preset: String,
    val durationSeconds: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val imageResId: Int
)
