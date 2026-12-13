package com.freetia.tv.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.freetia.tv.data.model.LanguageDirectoryEntity

@Dao
interface LanguageDirectoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rows: List<LanguageDirectoryEntity>)

    @Query("DELETE FROM language_directory")
    suspend fun clear()

    /** Callers pass at most 500 ids per call (SQLite variable limit, M-budget). */
    @Query("SELECT * FROM language_directory WHERE tvgId IN (:ids)")
    suspend fun forIds(ids: List<String>): List<LanguageDirectoryEntity>

    @Query("SELECT COUNT(*) FROM language_directory")
    suspend fun count(): Int
}
