package com.yondalog.data.model

import androidx.room.Entity
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "sync_deleted_items",
    primaryKeys = ["type", "primaryId", "secondaryId"]
)
data class SyncDeletedItem(
    val type: String,
    val primaryId: String,
    val secondaryId: String = "",
    val deletedAt: Long
)
