package com.yondalog.data.model

import androidx.room.Entity
import androidx.room.Fts4

@Fts4(contentEntity = MemoEntity::class)
@Entity(tableName = "memosFts")
data class MemoFts(
    val body: String
)
