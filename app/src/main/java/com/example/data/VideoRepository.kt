package com.example.data

import kotlinx.coroutines.flow.Flow

class VideoRepository(private val videoDao: VideoDao) {
    val allVideos: Flow<List<GeneratedVideo>> = videoDao.getAllVideos()

    suspend fun insertVideo(video: GeneratedVideo): Long {
        return videoDao.insertVideo(video)
    }

    suspend fun deleteVideo(video: GeneratedVideo) {
        videoDao.deleteVideo(video)
    }

    suspend fun clearAllVideos() {
        videoDao.clearAllVideos()
    }
}
