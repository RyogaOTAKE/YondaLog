package com.yondalog.data.db

import androidx.room.TypeConverter
import com.yondalog.data.model.BookStatus

class BookStatusConverter {
    @TypeConverter
    fun toStatus(value: String?): BookStatus? {
        return value?.let { BookStatus.valueOf(it) }
    }

    @TypeConverter
    fun fromStatus(status: BookStatus?): String? {
        return status?.name
    }
}
