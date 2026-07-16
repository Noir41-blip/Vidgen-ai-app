package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM generated_videos ORDER BY timestamp DESC")
    fun getAllVideos(): Flow<List<GeneratedVideo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: GeneratedVideo): Long

    @Delete
    suspend fun deleteVideo(video: GeneratedVideo)

    @Query("DELETE FROM generated_videos")
    suspend fun clearAllVideos()
}
