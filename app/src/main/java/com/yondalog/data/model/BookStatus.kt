package com.yondalog.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class BookStatus {
    CONSIDERING_PURCHASE,
    UNREAD,
    READING,
    FINISHED
}

fun BookStatus.label(): String = when (this) {
    BookStatus.CONSIDERING_PURCHASE -> "購入検討中"
    BookStatus.UNREAD -> "未読"
    BookStatus.READING -> "読書中"
    BookStatus.FINISHED -> "読了"
}
