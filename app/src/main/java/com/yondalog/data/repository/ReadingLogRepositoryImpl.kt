package com.yondalog.data.repository

import androidx.room.withTransaction
import com.yondalog.data.dao.BookDao
import com.yondalog.data.dao.CrossRefDao
import com.yondalog.data.dao.DeletedItemDao
import com.yondalog.data.dao.MemoDao
import com.yondalog.data.dao.MemoTagDao
import com.yondalog.data.db.AppDatabase
import com.yondalog.data.model.BackupJson
import com.yondalog.data.model.BookCard
import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.BookStatus
import com.yondalog.data.model.KindleItem
import com.yondalog.data.model.DefaultMemoTags
import com.yondalog.data.model.MemoBookCrossRef
import com.yondalog.data.model.MemoEntity
import com.yondalog.data.model.MemoTagEntity
import com.yondalog.data.model.MemoWithBooks
import com.yondalog.data.model.MonthlyBookCount
import com.yondalog.data.model.SyncDeletedItem
import com.yondalog.data.sync.DriveSyncManager
import com.yondalog.data.util.SeriesDetector
import com.yondalog.data.sync.SyncSettingsStore
import com.yondalog.domain.ReadingLogRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReadingLogRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val bookDao: BookDao,
    private val memoDao: MemoDao,
    private val memoTagDao: MemoTagDao,
    private val crossRefDao: CrossRefDao,
    private val deletedItemDao: DeletedItemDao,
    private val syncSettingsStore: SyncSettingsStore,
    private val syncManager: DriveSyncManager
) : ReadingLogRepository {
    override fun getBookCards(query: String, status: BookStatus?, bookIds: List<String>?): Flow<List<BookCard>> {
        return bookDao.getBookCards(query, status, bookIds)
    }

    override suspend fun getBookIdsForMemo(memoId: String): List<String> = withContext(Dispatchers.IO) {
        crossRefDao.getBookIdsForMemo(memoId)
    }

    override fun getBook(bookId: String): Flow<BookEntity?> {
        return bookDao.getByIdFlow(bookId)
    }

    override fun getAllBooks(): Flow<List<BookEntity>> {
        return bookDao.getAllFlow()
    }

    override suspend fun getAllBooksOnce(): List<BookEntity> = withContext(Dispatchers.IO) {
        bookDao.getAll()
    }

    override fun getMemosForBook(bookId: String): Flow<List<MemoWithBooks>> {
        return memoDao.getMemosWithBooksByBookId(bookId)
    }

    override suspend fun getMemoById(memoId: String): MemoEntity? = withContext(Dispatchers.IO) {
        memoDao.getById(memoId)
    }

    override suspend fun getMemoWithBooks(memoId: String): MemoWithBooks? = withContext(Dispatchers.IO) {
        memoDao.getMemoWithBooks(memoId)
    }

    override fun getMemoTags(): Flow<List<MemoTagEntity>> {
        return memoTagDao.getAllFlow().onStart { ensureDefaultMemoTags() }
    }

    override suspend fun getMemoTagsOnce(): List<MemoTagEntity> = withContext(Dispatchers.IO) {
        ensureDefaultMemoTags()
        memoTagDao.getAll()
    }

    override suspend fun addMemoTag(name: String): Boolean = withContext(Dispatchers.IO) {
        val normalized = name.trim()
        if (normalized.isBlank()) return@withContext false
        val now = System.currentTimeMillis()
        val inserted = memoTagDao.insert(MemoTagEntity(name = normalized, createdAt = now, updatedAt = now)) != -1L
        if (inserted) {
            recordLocalChange(now)
        }
        inserted
    }

    override suspend fun addBook(
        title: String,
        author: String?,
        publishedYear: Int?,
        sourceUrl: String?,
        isbn: String?,
        asin: String?,
        status: BookStatus
    ): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val book = BookEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            author = author?.takeIf { it.isNotBlank() },
            publishedYear = publishedYear,
            finishedAt = if (status == BookStatus.FINISHED) now else null,
            sourceUrl = sourceUrl?.takeIf { it.isNotBlank() },
            isbn = isbn?.takeIf { it.isNotBlank() },
            asin = asin?.takeIf { it.isNotBlank() },
            status = status,
            createdAt = now,
            updatedAt = now
        )
        bookDao.insert(book)
        deletedItemDao.deleteByPrimary("book", book.id)
        recordLocalChange(now)
        book.id
    }

    override suspend fun updateBook(book: BookEntity) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val current = bookDao.getById(book.id)
        val finishedAt = when {
            book.status != BookStatus.FINISHED -> null
            current?.status != BookStatus.FINISHED -> now
            book.finishedAt != null -> book.finishedAt
            else -> current?.finishedAt ?: now
        }
        bookDao.update(book.copy(updatedAt = now, finishedAt = finishedAt))
        deletedItemDao.deleteByPrimary("book", book.id)
        recordLocalChange(now)
    }

    override suspend fun deleteBookWithPolicy(bookId: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val memoIds = memoDao.getMemoIdsForBook(bookId)
            memoIds.forEach { memoId ->
                val count = crossRefDao.getMemoBookCount(memoId)
                deletedItemDao.insert(SyncDeletedItem("memoBook", memoId, bookId, now))
                if (count <= 1) {
                    memoDao.deleteById(memoId)
                    deletedItemDao.insert(SyncDeletedItem("memo", memoId, "", now))
                }
            }
            bookDao.deleteById(bookId)
            deletedItemDao.insert(SyncDeletedItem("book", bookId, "", now))
        }
        recordLocalChange(now)
    }

    override suspend fun addMemo(body: String, bookIds: List<String>, tagName: String?): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val memo = MemoEntity(
            id = UUID.randomUUID().toString(),
            body = body,
            tagName = tagName?.takeIf { it.isNotBlank() },
            createdAt = now,
            updatedAt = now
        )
        database.withTransaction {
            memoDao.insert(memo)
            crossRefDao.insertAll(bookIds.map { MemoBookCrossRef(memo.id, it, now) })
            bookDao.updateUpdatedAt(bookIds, now)
            deletedItemDao.deleteByPrimary("memo", memo.id)
            bookIds.forEach { bookId ->
                deletedItemDao.deleteByKey("memoBook", memo.id, bookId)
            }
        }
        recordLocalChange(now)
        memo.id
    }

    override suspend fun updateMemo(memoId: String, body: String, bookIds: List<String>, tagName: String?) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var didUpdate = false
        database.withTransaction {
            val existing = memoDao.getById(memoId) ?: return@withTransaction
            didUpdate = true
            val beforeBookIds = crossRefDao.getBookIdsForMemo(memoId)
            val updated = existing.copy(
                body = body,
                tagName = tagName?.takeIf { it.isNotBlank() },
                updatedAt = now
            )
            memoDao.update(updated)
            crossRefDao.deleteByMemoId(memoId)
            crossRefDao.insertAll(bookIds.map { MemoBookCrossRef(memoId, it, now) })
            bookDao.updateUpdatedAt(bookIds, now)
            val removed = beforeBookIds.toSet() - bookIds.toSet()
            val added = bookIds.toSet() - beforeBookIds.toSet()
            removed.forEach { bookId ->
                deletedItemDao.insert(SyncDeletedItem("memoBook", memoId, bookId, now))
            }
            added.forEach { bookId ->
                deletedItemDao.deleteByKey("memoBook", memoId, bookId)
            }
            deletedItemDao.deleteByPrimary("memo", memoId)
        }
        if (didUpdate) {
            recordLocalChange(now)
        }
    }

    override suspend fun deleteMemo(memoId: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val bookIds = crossRefDao.getBookIdsForMemo(memoId)
            memoDao.deleteById(memoId)
            deletedItemDao.insert(SyncDeletedItem("memo", memoId, "", now))
            bookIds.forEach { bookId ->
                deletedItemDao.insert(SyncDeletedItem("memoBook", memoId, bookId, now))
            }
        }
        recordLocalChange(now)
    }

    override suspend fun searchMemos(query: String, bookId: String?): List<MemoWithBooks> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val ftsQuery = trimmed
            .replace("\"", " ")
            .split(Regex("\\s+"))
            .joinToString(" ") { "${it}*" }
        val ftsResults = memoDao.searchMemosWithBooks(ftsQuery, bookId)
        if (ftsResults.isNotEmpty()) return@withContext ftsResults
        val likeQuery = trimmed
            .replace("!", "!!")
            .replace("%", "!%")
            .replace("_", "!_")
        memoDao.searchMemosWithBooksByLike(likeQuery, bookId)
    }

    override suspend fun getAllMemosWithBooks(): List<MemoWithBooks> = withContext(Dispatchers.IO) {
        memoDao.getAllMemosWithBooks()
    }

    override suspend fun exportBackup(): BackupJson = withContext(Dispatchers.IO) {
        val books = bookDao.getAll()
        val memos = memoDao.getAll()
        val tags = getMemoTagsOnce()
        val memoBooks = crossRefDao.getAll()
        val deletedItems = deletedItemDao.getAll()
        BackupJson(
            version = 3,
            exportedAt = System.currentTimeMillis(),
            books = books,
            memos = memos,
            tags = tags,
            memoBooks = memoBooks,
            deletedItems = deletedItems
        )
    }

    override suspend fun importBackup(backup: BackupJson) = withContext(Dispatchers.IO) {
        database.withTransaction {
            crossRefDao.deleteAll()
            memoDao.deleteAll()
            bookDao.deleteAll()
            deletedItemDao.deleteAll()
            memoTagDao.deleteAll()
            bookDao.insertAll(backup.books)
            memoDao.insertAll(backup.memos)
            memoTagDao.insertAll(backup.tags)
            ensureDefaultMemoTags()
            crossRefDao.insertAll(backup.memoBooks)
            deletedItemDao.insertAll(backup.deletedItems)
        }
    }

    override suspend fun importKindleBooks(items: List<KindleItem>): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var added = 0

        // 巻数インジケータを持つアイテムはシリーズ候補としてグループ化
        val withIndicator = items.filter { SeriesDetector.hasVolumeIndicator(it.title) }
        val withoutIndicator = items.filter { !SeriesDetector.hasVolumeIndicator(it.title) }

        val grouped = withIndicator.groupBy { SeriesDetector.extractSeriesTitle(it.title) }
        // 2冊以上がまとまったグループ → シリーズ1冊として登録
        val seriesGroups = grouped.filter { it.value.size >= 2 }
        // 1冊だけのグループ → スタンドアロンとして個別登録
        val standaloneItems = withoutIndicator + grouped.filter { it.value.size < 2 }.values.flatten()

        // シリーズグループを1冊に集約して登録
        seriesGroups.forEach { (seriesTitle, groupItems) ->
            if (bookDao.findByTitle(seriesTitle) != null) return@forEach
            val statuses = groupItems.map { if (it.readStatus == "READ") BookStatus.FINISHED else BookStatus.UNREAD }
            val status = resolveMergedStatus(statuses)
            val createdAt = groupItems.mapNotNull { if (it.acquiredTime > 0) it.acquiredTime else null }.minOrNull() ?: now
            val author = groupItems.firstOrNull { !it.authors.isNullOrBlank() }?.authors
            val book = BookEntity(
                id = UUID.randomUUID().toString(),
                title = seriesTitle,
                author = author?.takeIf { it.isNotBlank() },
                status = status,
                finishedAt = if (status == BookStatus.FINISHED) createdAt else null,
                createdAt = createdAt,
                updatedAt = createdAt
            )
            bookDao.insert(book)
            added++
        }

        // スタンドアロンアイテムを個別登録（従来の挙動）
        standaloneItems.forEach { item ->
            if (!item.asin.isNullOrBlank() && bookDao.findByAsin(item.asin) != null) return@forEach
            val isFinished = item.readStatus == "READ"
            val createdAt = if (item.acquiredTime > 0) item.acquiredTime else now
            val book = BookEntity(
                id = UUID.randomUUID().toString(),
                title = item.title,
                author = item.authors?.takeIf { it.isNotBlank() },
                asin = item.asin?.takeIf { it.isNotBlank() },
                coverUri = item.productImage?.takeIf { it.isNotBlank() },
                status = if (isFinished) BookStatus.FINISHED else BookStatus.UNREAD,
                finishedAt = if (isFinished) createdAt else null,
                createdAt = createdAt,
                updatedAt = createdAt
            )
            bookDao.insert(book)
            added++
        }

        if (added > 0) recordLocalChange(now)
        added
    }

    override suspend fun mergeBooksBySeries(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val allBooks = bookDao.getAll()

        // 巻数インジケータを持つ本のみ対象
        val booksWithVolume = allBooks.filter { SeriesDetector.hasVolumeIndicator(it.title) }
        val grouped = booksWithVolume.groupBy { SeriesDetector.extractSeriesTitle(it.title) }
        val toMerge = grouped.filter { it.value.size >= 2 }

        var mergedGroupCount = 0
        database.withTransaction {
            toMerge.forEach { (seriesTitle, books) ->
                // createdAt が最古の本をプライマリとして使用
                val sorted = books.sortedBy { it.createdAt }
                val primary = sorted.first()
                val secondaries = sorted.drop(1)

                // マージ後のステータスを決定
                val statuses = books.map { it.status }
                val mergedStatus = resolveMergedStatus(statuses)
                val finishedAt = if (mergedStatus == BookStatus.FINISHED) {
                    books.mapNotNull { it.finishedAt }.maxOrNull() ?: now
                } else null

                // プライマリ本のタイトルとステータスを更新
                bookDao.update(primary.copy(
                    title = seriesTitle,
                    status = mergedStatus,
                    finishedAt = finishedAt,
                    updatedAt = now
                ))

                // セカンダリ本のメモをプライマリに付け替えてから削除
                secondaries.forEach { secondary ->
                    val memoIds = memoDao.getMemoIdsForBook(secondary.id)
                    memoIds.forEach { memoId ->
                        crossRefDao.insertAll(listOf(MemoBookCrossRef(memoId, primary.id, now)))
                        crossRefDao.deleteByMemoIdAndBookId(memoId, secondary.id)
                    }
                    bookDao.deleteById(secondary.id)
                    deletedItemDao.insert(SyncDeletedItem("book", secondary.id, "", now))
                }

                mergedGroupCount++
            }
        }

        if (mergedGroupCount > 0) recordLocalChange(now)
        mergedGroupCount
    }

    override suspend fun getFinishedBooksByMonth(): List<MonthlyBookCount> = withContext(Dispatchers.IO) {
        bookDao.getFinishedBooksByMonth()
    }

    override suspend fun getFinishedBooksForMonth(month: String): List<BookEntity> = withContext(Dispatchers.IO) {
        bookDao.getFinishedBooksForMonth(month)
    }

    override suspend fun getFinishedBooksForYear(year: String): List<BookEntity> = withContext(Dispatchers.IO) {
        bookDao.getFinishedBooksForYear(year)
    }

    private suspend fun recordLocalChange(now: Long) {
        syncSettingsStore.markDirty(now)
        syncManager.enqueueForLocalChange()
    }

    private suspend fun ensureDefaultMemoTags() {
        val now = System.currentTimeMillis()
        memoTagDao.insertAll(DefaultMemoTags.map { MemoTagEntity(name = it, createdAt = now, updatedAt = now) })
    }

    private fun resolveMergedStatus(statuses: List<BookStatus>): BookStatus = when {
        statuses.any { it == BookStatus.READING } -> BookStatus.READING
        statuses.all { it == BookStatus.FINISHED } -> BookStatus.FINISHED
        statuses.any { it == BookStatus.UNREAD } -> BookStatus.UNREAD
        statuses.any { it == BookStatus.CONSIDERING_PURCHASE } -> BookStatus.CONSIDERING_PURCHASE
        else -> BookStatus.UNREAD
    }
}
