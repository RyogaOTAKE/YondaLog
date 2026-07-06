package com.yondalog.ui.util

import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.BookStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder

/**
 * [MarketplaceSearch] の URL 生成ロジックを検証するテストです。
 */
class MarketplaceSearchTest {

    private fun book(
        title: String = "銀河鉄道の夜",
        author: String? = "宮沢賢治",
        isbn: String? = null,
        asin: String? = null
    ): BookEntity = BookEntity(
        id = "test-id",
        title = title,
        author = author,
        isbn = isbn,
        asin = asin,
        status = BookStatus.CONSIDERING_PURCHASE,
        createdAt = 0L,
        updatedAt = 0L
    )

    private fun decodeQueryParam(url: String, name: String): String {
        val raw = url.substringAfter("$name=")
        return URLDecoder.decode(raw, "UTF-8")
    }

    @Test
    fun `searchKeyword はタイトルと著者を半角スペースで連結する`() {
        assertEquals("銀河鉄道の夜 宮沢賢治", MarketplaceSearch.searchKeyword(book()))
    }

    @Test
    fun `searchKeyword は著者が空ならタイトルのみを返す`() {
        assertEquals("銀河鉄道の夜", MarketplaceSearch.searchKeyword(book(author = "  ")))
    }

    @Test
    fun `mercariUrl は検索キーワード付きのメルカリ URL を返す`() {
        val url = MarketplaceSearch.mercariUrl(book())
        assertTrue(url.startsWith("https://jp.mercari.com/search?keyword="))
        assertEquals("銀河鉄道の夜 宮沢賢治", decodeQueryParam(url, "keyword"))
    }

    @Test
    fun `amazonUrl は ASIN があれば商品ページ URL を返す`() {
        val url = MarketplaceSearch.amazonUrl(book(asin = "B00ABCDEFG"))
        assertEquals("https://www.amazon.co.jp/dp/B00ABCDEFG", url)
    }

    @Test
    fun `amazonUrl は ASIN が無く ISBN があれば ISBN 検索 URL を返す`() {
        val url = MarketplaceSearch.amazonUrl(book(isbn = "9784001120929"))
        assertTrue(url.startsWith("https://www.amazon.co.jp/s?k="))
        assertEquals("9784001120929", decodeQueryParam(url, "k"))
    }

    @Test
    fun `amazonUrl は ASIN も ISBN も無ければタイトル検索 URL を返す`() {
        val url = MarketplaceSearch.amazonUrl(book())
        assertTrue(url.startsWith("https://www.amazon.co.jp/s?k="))
        assertEquals("銀河鉄道の夜 宮沢賢治", decodeQueryParam(url, "k"))
    }
}
