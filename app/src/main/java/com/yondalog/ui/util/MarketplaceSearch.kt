package com.yondalog.ui.util

import com.yondalog.data.model.BookEntity
import java.net.URLEncoder

/**
 * 購入検討中の本を各マーケットプレイスで探すための URL を組み立てるユーティリティです。
 *
 * Android の `Uri` に依存しないよう `URLEncoder` を用いており、純粋な JVM 上で単体テストできます。
 */
object MarketplaceSearch {

    /** メルカリの Android アプリのパッケージ名です。この指定でアプリを直接開きます。 */
    const val MERCARI_PACKAGE = "com.kouzoh.mercari"

    private const val MERCARI_SEARCH_BASE = "https://jp.mercari.com/search"
    private const val AMAZON_ITEM_BASE = "https://www.amazon.co.jp/dp/"
    private const val AMAZON_SEARCH_BASE = "https://www.amazon.co.jp/s"

    /**
     * 本のタイトルと著者から検索キーワードを組み立てる。
     *
     * @param book 対象の本
     * @return タイトルと著者を半角スペースで連結したキーワード
     */
    fun searchKeyword(book: BookEntity): String {
        val author = book.author?.takeIf { it.isNotBlank() }?.trim()
        return listOfNotNull(book.title.trim(), author).joinToString(" ")
    }

    /**
     * メルカリの検索結果ページの URL を組み立てる。
     *
     * @param book 対象の本
     * @return タイトルと著者をキーワードにしたメルカリ検索 URL
     */
    fun mercariUrl(book: BookEntity): String {
        val keyword = encode(searchKeyword(book))
        return "$MERCARI_SEARCH_BASE?keyword=$keyword"
    }

    /**
     * Amazon の URL を組み立てる。
     *
     * ASIN があれば商品ページへ直接遷移し、無ければ ISBN またはタイトルをキーワードにした
     * 検索ページへ遷移します。
     *
     * @param book 対象の本
     * @return Amazon の商品ページまたは検索ページの URL
     */
    fun amazonUrl(book: BookEntity): String {
        val asin = book.asin?.takeIf { it.isNotBlank() }?.trim()
        if (asin != null) {
            return "$AMAZON_ITEM_BASE$asin"
        }
        val isbn = book.isbn?.takeIf { it.isNotBlank() }?.trim()
        val keyword = isbn ?: searchKeyword(book)
        return "$AMAZON_SEARCH_BASE?k=${encode(keyword)}"
    }

    /**
     * 文字列を URL クエリ用にパーセント エンコードする。
     *
     * `URLEncoder` は空白を "+" に変換しますが、検索クエリでは問題なく解釈されます。
     *
     * @param value エンコード対象の文字列
     * @return エンコード後の文字列
     */
    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
