package com.yondalog.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.yondalog.data.model.BookCard
import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.BookStatus
import com.yondalog.data.model.MonthlyBookCount
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(books: List<BookEntity>)

    @Update
    suspend fun update(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteById(bookId: String)

    @Query("DELETE FROM books")
    suspend fun deleteAll()

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun getByIdFlow(bookId: String): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getById(bookId: String): BookEntity?

    @Query("SELECT * FROM books ORDER BY title")
    fun getAllFlow(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books ORDER BY title")
    suspend fun getAll(): List<BookEntity>

    @Query(
        """
        SELECT b.*,
          (SELECT COUNT(*) FROM memo_books mb WHERE mb.bookId = b.id) AS memoCount,
          (SELECT SUBSTR(m.body, 1, 80)
             FROM memos m
             INNER JOIN memo_books mb2 ON m.id = mb2.memoId
            WHERE mb2.bookId = b.id
            ORDER BY m.createdAt DESC
            LIMIT 1) AS latestMemoSnippet
        FROM books b
        WHERE (:query IS NULL OR :query = '' OR b.title LIKE '%' || :query || '%' OR b.author LIKE '%' || :query || '%')
          AND (:status IS NULL OR b.status = :status)
          AND (:bookIds IS NULL OR b.id IN (:bookIds))
        ORDER BY b.updatedAt DESC
        """
    )
    fun getBookCards(query: String?, status: BookStatus?, bookIds: List<String>?): Flow<List<BookCard>>

    @Query("UPDATE books SET updatedAt = :timestamp WHERE id IN (:bookIds)")
    suspend fun updateUpdatedAt(bookIds: List<String>, timestamp: Long)

    @Query("SELECT * FROM books WHERE asin = :asin LIMIT 1")
    suspend fun findByAsin(asin: String): BookEntity?

    @Query("SELECT * FROM books WHERE title = :title LIMIT 1")
    suspend fun findByTitle(title: String): BookEntity?

    @Query(
        """
        SELECT strftime('%Y-%m', finishedAt / 1000, 'unixepoch') AS month,
               COUNT(*) AS count
        FROM books
        WHERE finishedAt IS NOT NULL
        GROUP BY month
        ORDER BY month ASC
        """
    )
    suspend fun getFinishedBooksByMonth(): List<MonthlyBookCount>

    @Query(
        """
        SELECT *
        FROM books
        WHERE finishedAt IS NOT NULL
          AND strftime('%Y-%m', finishedAt / 1000, 'unixepoch') = :month
        ORDER BY finishedAt DESC
        """
    )
    suspend fun getFinishedBooksForMonth(month: String): List<BookEntity>

    @Query(
        """
        SELECT *
        FROM books
        WHERE finishedAt IS NOT NULL
          AND strftime('%Y', finishedAt / 1000, 'unixepoch') = :year
        ORDER BY finishedAt DESC
        """
    )
    suspend fun getFinishedBooksForYear(year: String): List<BookEntity>
}
