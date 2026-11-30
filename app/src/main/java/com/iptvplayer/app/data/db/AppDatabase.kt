package com.iptvplayer.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.iptvplayer.app.data.db.dao.FavoriteDao
import com.iptvplayer.app.data.db.dao.HiddenCategoryDao
import com.iptvplayer.app.data.db.dao.HiddenChannelDao
import com.iptvplayer.app.data.db.dao.RecentDao
import com.iptvplayer.app.data.db.entity.FavoriteEntity
import com.iptvplayer.app.data.db.entity.HiddenCategoryEntity
import com.iptvplayer.app.data.db.entity.HiddenChannelEntity
import com.iptvplayer.app.data.db.entity.RecentEntity

@Database(
    entities = [FavoriteEntity::class, RecentEntity::class, HiddenCategoryEntity::class, HiddenChannelEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun recentDao(): RecentDao
    abstract fun hiddenCategoryDao(): HiddenCategoryDao
    abstract fun hiddenChannelDao(): HiddenChannelDao

    companion object {
        /** v2 adds hidden channels. SQL must match what Room generates for HiddenChannelEntity. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `hidden_channels` (`streamId` INTEGER NOT NULL, PRIMARY KEY(`streamId`))"
                )
            }
        }
    }
}
