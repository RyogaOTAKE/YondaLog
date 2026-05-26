package com.yondalog.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.yondalog.data.model.MemoTagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoTagDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: MemoTagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(tags: List<MemoTagEntity>)

    @Query("SELECT * FROM memo_tags ORDER BY createdAt ASC, name ASC")
    fun getAllFlow(): Flow<List<MemoTagEntity>>

    @Query("SELECT * FROM memo_tags ORDER BY createdAt ASC, name ASC")
    suspend fun getAll(): List<MemoTagEntity>

    @Query("DELETE FROM memo_tags")
    suspend fun deleteAll()
}
