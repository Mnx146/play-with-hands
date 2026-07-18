package com.example.data

import kotlinx.coroutines.flow.Flow

class LeaderboardRepository(private val leaderboardDao: LeaderboardDao) {
    val topScores: Flow<List<LeaderboardEntry>> = leaderboardDao.getTopScores()

    suspend fun insert(entry: LeaderboardEntry) {
        leaderboardDao.insertEntry(entry)
    }

    suspend fun clear() {
        leaderboardDao.clearAll()
    }
}
