package com.yondalog.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.yondalog.data.model.SyncDeletedItem

@Dao
interface DeletedItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SyncDeletedItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SyncDeletedItem>)

    @Query("SELECT * FROM sync_deleted_items")
    suspend fun getAll(): List<SyncDeletedItem>

    @Query("DELETE FROM sync_deleted_items")
    suspend fun deleteAll()

    @Query("DELETE FROM sync_deleted_items WHERE type = :type AND primaryId = :primaryId AND secondaryId = :secondaryId")
    suspend fun deleteByKey(type: String, primaryId: String, secondaryId: String = "")

    @Query("DELETE FROM sync_deleted_items WHERE type = :type AND primaryId = :primaryId")
    suspend fun deleteByPrimary(type: String, primaryId: String)
}
