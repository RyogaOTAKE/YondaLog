package com.yondalog.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val formatter = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())

fun formatTimestamp(timestamp: Long): String {
    return formatter.format(Date(timestamp))
}
