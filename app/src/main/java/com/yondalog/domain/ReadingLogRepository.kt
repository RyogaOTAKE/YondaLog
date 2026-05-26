package com.yondalog.domain

import com.yondalog.data.model.BackupJson
import com.yondalog.data.model.BookCard
import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.BookStatus
import com.yondalog.data.model.KindleItem
import com.yondalog.data.model.MemoEntity
import com.yondalog.data.model.MemoTagEntity
import com.yondalog.data.model.MemoWithBooks
import com.yondalog.data.model.MonthlyBookCount
import kotlinx.coroutines.flow.Flow

interface ReadingLogRepository {
    fun getBookCards(query: String, status: BookStatus?, bookIds: List<String>? = null): Flow<List<BookCard>>
    suspend fun getBookIdsForMemo(memoId: String): List<String>
    fun getBook(bookId: String): Flow<BookEntity?>
    fun getAllBooks(): Flow<List<BookEntity>>
    suspend fun getAllBooksOnce(): List<BookEntity>
    fun getMemosForBook(bookId: String): Flow<List<MemoWithBooks>>
    suspend fun getMemoById(memoId: String): MemoEntity?
    suspend fun getMemoWithBooks(memoId: String): MemoWithBooks?
    fun getMemoTags(): Flow<List<MemoTagEntity>>
    suspend fun getMemoTagsOnce(): List<MemoTagEntity>
    suspend fun addMemoTag(name: String): Boolean
    suspend fun addBook(
        title: String,
        author: String?,
        publishedYear: Int?,
        sourceUrl: String?,
        isbn: String?,
        asin: String?,
        status: BookStatus
    ): String
    suspend fun updateBook(book: BookEntity)
    suspend fun deleteBookWithPolicy(bookId: String)
    suspend fun addMemo(body: String, bookIds: List<String>, tagName: String?): String
    suspend fun updateMemo(memoId: String, body: String, bookIds: List<String>, tagName: String?)
    suspend fun deleteMemo(memoId: String)
    suspend fun searchMemos(query: String, bookId: String?): List<MemoWithBooks>
    suspend fun getAllMemosWithBooks(): List<MemoWithBooks>
    suspend fun exportBackup(): BackupJson
    suspend fun importBackup(backup: BackupJson)
    suspend fun importKindleBooks(items: List<KindleItem>): Int
    suspend fun mergeBooksBySeries(): Int
    suspend fun getFinishedBooksByMonth(): List<MonthlyBookCount>
    suspend fun getFinishedBooksForMonth(month: String): List<BookEntity>
    suspend fun getFinishedBooksForYear(year: String): List<BookEntity>
}
