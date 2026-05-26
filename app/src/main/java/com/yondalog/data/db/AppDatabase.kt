package com.yondalog.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yondalog.data.dao.BookDao
import com.yondalog.data.dao.CrossRefDao
import com.yondalog.data.dao.DeletedItemDao
import com.yondalog.data.dao.MemoDao
import com.yondalog.data.dao.MemoTagDao
import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.MemoTagEntity
import com.yondalog.data.model.MemoBookCrossRef
import com.yondalog.data.model.MemoEntity
import com.yondalog.data.model.MemoFts
import com.yondalog.data.model.SyncDeletedItem

@Database(
    entities = [
        BookEntity::class,
        MemoEntity::class,
        MemoTagEntity::class,
        MemoBookCrossRef::class,
        MemoFts::class,
        SyncDeletedItem::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(BookStatusConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun memoDao(): MemoDao
    abstract fun memoTagDao(): MemoTagDao
    abstract fun crossRefDao(): CrossRefDao
    abstract fun deletedItemDao(): DeletedItemDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_deleted_items (
                        type TEXT NOT NULL,
                        primaryId TEXT NOT NULL,
                        secondaryId TEXT NOT NULL,
                        deletedAt INTEGER NOT NULL,
                        PRIMARY KEY(type, primaryId, secondaryId)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN publishedYear INTEGER")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN finishedAt INTEGER")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE memos ADD COLUMN tagName TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS memo_tags (
                        name TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(name)
                    )
                    """.trimIndent()
                )
                val now = System.currentTimeMillis()
                listOf("引用", "感想", "嫌いな点").forEach { name ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO memo_tags(name, createdAt, updatedAt) VALUES(?, ?, ?)",
                        arrayOf(name, now, now)
                    )
                }
            }
        }
    }
}
