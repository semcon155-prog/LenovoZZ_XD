package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        FolderEntity::class,
        ProjectEntity::class,
        SavedPromptEntity::class,
        CharacterEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TagwatDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun folderDao(): FolderDao
    abstract fun projectDao(): ProjectDao
    abstract fun savedPromptDao(): SavedPromptDao
    abstract fun characterDao(): CharacterDao

    companion object {
        @Volatile
        private var INSTANCE: TagwatDatabase? = null

        fun getInstance(context: Context): TagwatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TagwatDatabase::class.java,
                    "tagwat_ai_soft.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
