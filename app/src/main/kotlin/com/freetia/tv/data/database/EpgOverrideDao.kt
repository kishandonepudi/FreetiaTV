package com.freetia.tv.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.freetia.tv.data.model.EpgOverrideEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EpgOverrideDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: EpgOverrideEntity)

    @Query("DELETE FROM epg_overrides WHERE playlistId = :playlistId AND channelKey = :channelKey")
    suspend fun delete(playlistId: Long, channelKey: String)

    @Query("SELECT * FROM epg_overrides WHERE playlistId = :playlistId")
    suspend fun forPlaylist(playlistId: Long): List<EpgOverrideEntity>

    @Query("SELECT * FROM epg_overrides WHERE playlistId = :playlistId")
    fun observeForPlaylist(playlistId: Long): Flow<List<EpgOverrideEntity>>
}
