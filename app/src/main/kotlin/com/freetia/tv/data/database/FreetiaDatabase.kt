package com.freetia.tv.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.freetia.tv.BuildConfig
import com.freetia.tv.data.model.*

@Database(
    entities = [
        ProfileEntity::class,
        PlaylistEntity::class,
        ChannelEntity::class,
        FavouriteEntity::class,
        GroupEntity::class,
        GroupChannelCrossRef::class,
        LockedChannelEntity::class,
        CategoryLockEntity::class,
        ReminderEntity::class,
        EpgProgrammeEntity::class,
        EpgChannelEntity::class,
        RecentChannelEntity::class,
        PlaylistHealthCheckEntity::class,
        LanguageDirectoryEntity::class,
        EpgOverrideEntity::class,
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class FreetiaDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playlistSyncDao(): PlaylistSyncDao
    abstract fun channelDao(): ChannelDao
    abstract fun favouriteDao(): FavouriteDao
    abstract fun groupDao(): GroupDao
    abstract fun lockedChannelDao(): LockedChannelDao
    abstract fun reminderDao(): ReminderDao
    abstract fun epgDao(): EpgDao
    abstract fun recentChannelDao(): RecentChannelDao
    abstract fun healthCheckDao(): PlaylistHealthCheckDao
    abstract fun languageDirectoryDao(): LanguageDirectoryDao
    abstract fun epgOverrideDao(): EpgOverrideDao

    companion object {
        @Volatile
        private var INSTANCE: FreetiaDatabase? = null

        /** Favourites, recents and groups reference profile 1 by default, so it must exist before any insert. */
        val SeedDefaultProfile = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT OR IGNORE INTO profiles (id, name, isChild, safetyLevel, avatarIndex, createdTime) " +
                        "VALUES ($DEFAULT_PROFILE_ID, 'Me', 0, '${SafetyLevel.OFF}', 0, ${System.currentTimeMillis()})"
                )
            }
        }

        /** Testers already run schema 1 (v1.0.5), so from here on every change needs a real migration. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE channels ADD COLUMN autoLanguage TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS language_directory " +
                        "(tvgId TEXT NOT NULL, languages TEXT NOT NULL, PRIMARY KEY(tvgId))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS epg_overrides (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "playlistId INTEGER NOT NULL, channelKey TEXT NOT NULL, epgChannelId TEXT NOT NULL, " +
                        "FOREIGN KEY(playlistId) REFERENCES playlists(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_epg_overrides_playlistId_channelKey " +
                        "ON epg_overrides (playlistId, channelKey)"
                )
            }
        }

        fun getDatabase(context: Context): FreetiaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FreetiaDatabase::class.java,
                    "freetia_database"
                )
                    .addCallback(SeedDefaultProfile)
                    .addMigrations(MIGRATION_1_2)
                    .apply {
                        // Debug installs from pre-release schema drafts are simply rebuilt.
                        if (BuildConfig.DEBUG) fallbackToDestructiveMigration()
                    }
                    .build().also { INSTANCE = it }
            }
    }
}
