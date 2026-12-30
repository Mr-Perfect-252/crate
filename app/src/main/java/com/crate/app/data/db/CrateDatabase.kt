package com.crate.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SongEntity::class, PlaylistEntity::class, PlaylistSongEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CrateDatabase : RoomDatabase() {
    abstract fun crateDao(): CrateDao

    companion object {
        @Volatile
        private var INSTANCE: CrateDatabase? = null

        fun getInstance(context: Context): CrateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CrateDatabase::class.java,
                    "crate_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
