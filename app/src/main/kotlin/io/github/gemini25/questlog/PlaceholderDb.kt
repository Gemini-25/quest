package io.github.gemini25.questlog

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "placeholder")
data class PlaceholderEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String)

@Dao
interface PlaceholderDao {
    @Insert suspend fun insert(e: PlaceholderEntity): Long
    @Query("SELECT * FROM placeholder") fun observe(): Flow<List<PlaceholderEntity>>
}

@Database(entities = [PlaceholderEntity::class], version = 1)
abstract class PlaceholderDb : RoomDatabase() {
    abstract fun dao(): PlaceholderDao
}
