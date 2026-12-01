package app.smsbombshield.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BombEventDao {
    @Insert
    suspend fun insert(event: BombEvent): Long

    @Query("SELECT * FROM events WHERE timestamp >= :since")
    suspend fun since(since: Long): List<BombEvent>

    @Query("SELECT * FROM events ORDER BY timestamp DESC LIMIT 500")
    fun observeRecent(): Flow<List<BombEvent>>

    @Query("SELECT * FROM events ORDER BY timestamp ASC")
    suspend fun all(): List<BombEvent>

    @Query("DELETE FROM events")
    suspend fun clear()

    @Query("DELETE FROM events WHERE timestamp < :before")
    suspend fun purgeBefore(before: Long)
}
