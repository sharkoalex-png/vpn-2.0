package tech.sharko.vpn.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ServerEntity::class, LogEntity::class], version = 4, exportSchema = false)
abstract class SharkoDatabase : RoomDatabase() {
    abstract fun serverDao(): ServerDao

    abstract fun logDao(): LogDao

    companion object {
        @Volatile
        private var instance: SharkoDatabase? = null

        fun get(context: Context): SharkoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SharkoDatabase::class.java,
                    "sharko.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
