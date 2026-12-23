package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import java.io.File

@Dao
interface CreationDao {
    @Query("SELECT * FROM creations ORDER BY createdAt DESC")
    fun getAllCreations(): Flow<List<CreationItem>>

    @Query("SELECT * FROM creations WHERE mediaKind = :kind ORDER BY createdAt DESC")
    fun getCreationsByKind(kind: String): Flow<List<CreationItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreation(item: CreationItem): Long

    @Query("DELETE FROM creations WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [CreationItem::class], version = 1, exportSchema = false)
abstract class CreationDatabase : RoomDatabase() {
    abstract fun creationDao(): CreationDao

    companion object {
        @Volatile
        private var INSTANCE: CreationDatabase? = null

        fun getInstance(context: Context): CreationDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CreationDatabase::class.java,
                    "ebdaa_studio_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class CreationRepository(private val dao: CreationDao) {
    val allCreations: Flow<List<CreationItem>> = dao.getAllCreations()

    suspend fun saveCreation(item: CreationItem): Long = dao.insertCreation(item)

    suspend fun deleteCreation(item: CreationItem) {
        dao.deleteById(item.id)
        runCatching {
            val file = File(item.filePath)
            if (file.exists()) file.delete()
            if (item.thumbnailPath != item.filePath) {
                val thumb = File(item.thumbnailPath)
                if (thumb.exists()) thumb.delete()
            }
        }
    }
}
