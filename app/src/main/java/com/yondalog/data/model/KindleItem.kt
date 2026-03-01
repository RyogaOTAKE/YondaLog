package com.yondalog.data.model

import kotlinx.serialization.Serializable

@Serializable
data class KindleItem(
    val title: String,
    val authors: String? = null,
    val acquiredTime: Long = 0L,
    val readStatus: String = "",
    val asin: String? = null,
    val productImage: String? = null
)
