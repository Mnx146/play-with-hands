package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leaderboard")
data class LeaderboardEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playerName: String,
    val score: Int, // The high score (representing local wins or streak)
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val timestamp: Long = System.currentTimeMillis()
)
