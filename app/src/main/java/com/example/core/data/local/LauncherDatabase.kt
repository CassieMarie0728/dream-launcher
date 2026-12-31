package com.example.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AppEntry::class,
        FolderEntity::class,
        FolderMemberEntity::class,
        HomePageEntity::class,
        HomeItemEntity::class,
        ShelfItemEntity::class,
        CodeSnippetEntity::class,
        PromptEntryEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun folderDao(): FolderDao
    abstract fun folderMemberDao(): FolderMemberDao
    abstract fun homeDao(): HomeDao
    abstract fun shelfDao(): ShelfDao
    abstract fun vaultDao(): VaultDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE home_items ADD COLUMN swipeUpTargetKey TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE folders ADD COLUMN coverMode TEXT NOT NULL DEFAULT 'GRID_2X2'")
                db.execSQL("ALTER TABLE folders ADD COLUMN coverSymbol TEXT")
                db.execSQL("ALTER TABLE folders ADD COLUMN coverPackIconName TEXT")
                db.execSQL("ALTER TABLE folders ADD COLUMN cornerRadiusDp REAL NOT NULL DEFAULT 14.0")
                db.execSQL("ALTER TABLE folders ADD COLUMN openingStyle TEXT NOT NULL DEFAULT 'CARD'")
                db.execSQL("ALTER TABLE folders ADD COLUMN sortMode TEXT NOT NULL DEFAULT 'ALPHABETICAL'")
                db.execSQL("ALTER TABLE folders ADD COLUMN manualOrderKeys TEXT")
                db.execSQL("ALTER TABLE folders ADD COLUMN parentFolderId TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS folder_members (folderId TEXT NOT NULL, componentKey TEXT NOT NULL, sortOrder INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(folderId, componentKey))"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE apps ADD COLUMN customPackIconSpec TEXT")
                db.execSQL("ALTER TABLE apps ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE apps ADD COLUMN customTags TEXT")
                db.execSQL("ALTER TABLE apps ADD COLUMN customBadgeColorHex TEXT")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE apps ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE apps ADD COLUMN preferFreeform INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE folders ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE apps ADD COLUMN lastLaunchedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS code_snippets (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        language TEXT NOT NULL DEFAULT 'kotlin',
                        code TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        tags TEXT NOT NULL DEFAULT '',
                        folderName TEXT NOT NULL DEFAULT '',
                        isFavorite INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0,
                        githubSha TEXT,
                        githubPath TEXT,
                        syncedAt INTEGER NOT NULL DEFAULT 0,
                        syncDirty INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS prompt_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        body TEXT NOT NULL,
                        bodyFormat TEXT NOT NULL DEFAULT 'NORMAL',
                        variablesJson TEXT NOT NULL DEFAULT '[]',
                        imageUri TEXT,
                        tags TEXT NOT NULL DEFAULT '',
                        collectionName TEXT NOT NULL DEFAULT '',
                        promptType TEXT NOT NULL DEFAULT 'TEXT',
                        isFavorite INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0,
                        githubSha TEXT,
                        githubPath TEXT,
                        syncedAt INTEGER NOT NULL DEFAULT 0,
                        syncDirty INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE apps ADD COLUMN customIconShape TEXT")
            }
        }

        fun getInstance(context: Context): LauncherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "blackout_launcher.db"
                )
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
