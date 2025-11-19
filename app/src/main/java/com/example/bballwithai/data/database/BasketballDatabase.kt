package com.example.bballwithai.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.bballwithai.data.dao.SessionDao
import com.example.bballwithai.data.dao.ShotDao
import com.example.bballwithai.data.entity.Session
import com.example.bballwithai.data.entity.Shot

@Database(
    entities = [Session::class, Shot::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BasketballDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun shotDao(): ShotDao

    companion object {
        @Volatile
        private var INSTANCE: BasketballDatabase? = null

        fun getDatabase(context: Context): BasketballDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BasketballDatabase::class.java,
                    "basketball_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
