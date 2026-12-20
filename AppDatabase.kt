package ru.bemz.smeny.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Локальное хранилище приложения (Room). */
@Database(
    entities = [User::class, Schedule::class, Section::class, Employee::class, Shift::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): ShiftDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "smeny.db").build()
    }
}
