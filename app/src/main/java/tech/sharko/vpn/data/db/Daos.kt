package tech.sharko.vpn.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerDao {
    @Query("SELECT * FROM servers ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ServerEntity>>

    @Query("SELECT * FROM servers WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ServerEntity?

    @Query("SELECT COUNT(*) FROM servers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(server: ServerEntity)

    @Query("UPDATE servers SET latencyMs = :latency, latencyCheckedAt = :checkedAt WHERE id = :id")
    suspend fun updateLatency(id: String, latency: Int?, checkedAt: Long)

    @Query("DELETE FROM servers WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT id FROM servers WHERE sourceUrl = :sourceUrl")
    suspend fun idsForSource(sourceUrl: String): List<String>

    @Query("DELETE FROM servers WHERE sourceUrl = :sourceUrl AND id NOT IN (:keep)")
    suspend fun deleteStaleForSource(sourceUrl: String, keep: List<String>)

    @Query("DELETE FROM servers WHERE sourceUrl = :sourceUrl")
    suspend fun deleteBySource(sourceUrl: String)
}

@Dao
interface LogDao {
    @Query("SELECT * FROM logs ORDER BY timestamp DESC, id DESC LIMIT 1000")
    fun observeAll(): Flow<List<LogEntity>>

    @Query("SELECT * FROM logs ORDER BY timestamp DESC, id DESC LIMIT 1000")
    suspend fun snapshot(): List<LogEntity>

    @Insert
    suspend fun insert(log: LogEntity): Long

    @Query("DELETE FROM logs")
    suspend fun clear()

    @Query("DELETE FROM logs WHERE timestamp < :threshold")
    suspend fun deleteOlderThan(threshold: Long)
}
