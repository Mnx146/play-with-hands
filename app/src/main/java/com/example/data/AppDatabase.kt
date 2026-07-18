package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [LeaderboardEntry::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun leaderboardDao(): LeaderboardDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sps_database"
                )
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    val dao = database.leaderboardDao()
                    // Seed initial offline "global" champions for competitive spirit
                    dao.insertEntry(LeaderboardEntry(playerName = "SPS_Champ_99", score = 15, wins = 25, losses = 5, draws = 4))
                    dao.insertEntry(LeaderboardEntry(playerName = "AI_Overlord_3000", score = 12, wins = 22, losses = 8, draws = 2))
                    dao.insertEntry(LeaderboardEntry(playerName = "Roshambo_Queen", score = 9, wins = 18, losses = 6, draws = 5))
                    dao.insertEntry(LeaderboardEntry(playerName = "Zen_Master", score = 7, wins = 14, losses = 9, draws = 6))
                    dao.insertEntry(LeaderboardEntry(playerName = "Arcade_King", score = 5, wins = 10, losses = 7, draws = 3))
                }
            }
        }
    }
}
