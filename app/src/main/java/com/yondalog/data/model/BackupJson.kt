package com.yondalog.data.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupJson(
    val version: Int = 2,
    val exportedAt: Long,
    val books: List<BookEntity>,
    val memos: List<MemoEntity>,
    val memoBooks: List<MemoBookCrossRef>,
    val deletedItems: List<SyncDeletedItem> = emptyList()
)
