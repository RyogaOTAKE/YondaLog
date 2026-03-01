package com.yondalog.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.yondalog.data.model.MemoBookCrossRef

@Dao
interface CrossRefDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MemoBookCrossRef>)

    @Query("DELETE FROM memo_books WHERE memoId = :memoId")
    suspend fun deleteByMemoId(memoId: String)

    @Query("DELETE FROM memo_books WHERE bookId = :bookId")
    suspend fun deleteByBookId(bookId: String)

    @Query("DELETE FROM memo_books WHERE memoId = :memoId AND bookId = :bookId")
    suspend fun deleteByMemoIdAndBookId(memoId: String, bookId: String)

    @Query("SELECT COUNT(*) FROM memo_books WHERE memoId = :memoId")
    suspend fun getMemoBookCount(memoId: String): Int

    @Query("SELECT bookId FROM memo_books WHERE memoId = :memoId")
    suspend fun getBookIdsForMemo(memoId: String): List<String>

    @Query("SELECT * FROM memo_books")
    suspend fun getAll(): List<MemoBookCrossRef>

    @Query("DELETE FROM memo_books")
    suspend fun deleteAll()
}
