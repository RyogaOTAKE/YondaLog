package com.yondalog.data.model

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class MemoWithBooks(
    @Embedded val memo: MemoEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = MemoBookCrossRef::class,
            parentColumn = "memoId",
            entityColumn = "bookId"
        )
    )
    val books: List<BookEntity>
)
