package com.yondalog.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.yondalog.data.model.MemoEntity
import com.yondalog.data.model.MemoWithBooks
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(memo: MemoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(memos: List<MemoEntity>)

    @Update
    suspend fun update(memo: MemoEntity)

    @Query("DELETE FROM memos WHERE id = :memoId")
    suspend fun deleteById(memoId: String)

    @Query("DELETE FROM memos")
    suspend fun deleteAll()

    @Query("SELECT * FROM memos")
    suspend fun getAll(): List<MemoEntity>

    @Query("SELECT * FROM memos WHERE id = :memoId")
    suspend fun getById(memoId: String): MemoEntity?

    @Query("SELECT * FROM memos WHERE id = :memoId")
    fun getByIdFlow(memoId: String): Flow<MemoEntity?>

    @Transaction
    @Query("SELECT * FROM memos WHERE id = :memoId")
    suspend fun getMemoWithBooks(memoId: String): MemoWithBooks?

    @Query("SELECT memoId FROM memo_books WHERE bookId = :bookId")
    suspend fun getMemoIdsForBook(bookId: String): List<String>

    @Transaction
    @Query(
        """
        SELECT memos.* FROM memos
        INNER JOIN memo_books ON memos.id = memo_books.memoId
        WHERE memo_books.bookId = :bookId
        ORDER BY memos.createdAt DESC
        """
    )
    fun getMemosWithBooksByBookId(bookId: String): Flow<List<MemoWithBooks>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT memos.* FROM memos
        JOIN memosFts ON memos.rowid = memosFts.rowid
        JOIN memo_books ON memos.id = memo_books.memoId
        WHERE memosFts.body MATCH :ftsQuery
          AND (:bookId IS NULL OR memo_books.bookId = :bookId)
        ORDER BY memos.updatedAt DESC
        """
    )
    suspend fun searchMemosWithBooks(ftsQuery: String, bookId: String?): List<MemoWithBooks>

    @Transaction
    @Query(
        """
        SELECT DISTINCT memos.* FROM memos
        JOIN memo_books ON memos.id = memo_books.memoId
        WHERE memos.body LIKE '%' || :query || '%' ESCAPE '!'
          AND (:bookId IS NULL OR memo_books.bookId = :bookId)
        ORDER BY memos.updatedAt DESC
        """
    )
    suspend fun searchMemosWithBooksByLike(query: String, bookId: String?): List<MemoWithBooks>

    @Transaction
    @Query(
        """
        SELECT DISTINCT memos.* FROM memos
        JOIN memo_books ON memos.id = memo_books.memoId
        ORDER BY memos.updatedAt DESC
        """
    )
    suspend fun getAllMemosWithBooks(): List<MemoWithBooks>
}
