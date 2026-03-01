package com.yondalog.data.metadata

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class BookMetadataService @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json
) {
    suspend fun fetchFromIsbn(isbnRaw: String): BookMetadata? = withContext(Dispatchers.IO) {
        val normalized = normalizeIsbn(isbnRaw) ?: return@withContext null
        val asin = if (normalized.length == 10) normalized else null
        val isbn = if (normalized.length == 10) isbn10To13(normalized) else normalized
        val request = Request.Builder()
            .url("https://api.openbd.jp/v1/get?isbn=$isbn")
            .header("User-Agent", "YondaLog")
            .build()
        val response = client.newCall(request).execute()
        if (!response.isSuccessful) return@withContext null
        val body = response.body?.string() ?: return@withContext null
        val result = runCatching {
            json.decodeFromString(ListSerializer(OpenBdBook.serializer()), body)
        }.getOrNull()?.firstOrNull() ?: return@withContext null
        val summary = result.summary ?: return@withContext null
        BookMetadata(
            title = summary.title?.trim().takeIf { !it.isNullOrBlank() },
            author = normalizeAuthor(summary.author),
            publishedYear = extractPublishedYear(summary.pubdate),
            isbn = summary.isbn?.trim().takeIf { !it.isNullOrBlank() },
            asin = asin,
            coverUrl = summary.cover?.trim().takeIf { !it.isNullOrBlank() }
        )
    }

    suspend fun fetchFromAsin(asinRaw: String): BookMetadata? = withContext(Dispatchers.IO) {
        val asin = normalizeAsin(asinRaw) ?: return@withContext null
        val isbnLike = Regex("^\\d{9}[\\dX]$").matches(asin)
        if (isbnLike) {
            val openBd = fetchFromIsbn(asin)
            if (openBd != null) return@withContext openBd.copy(asin = asin)
        }
        val url = "https://www.amazon.co.jp/dp/$asin"
        fetchFromUrl(url, asin)
    }

    suspend fun fetchFromUrlOrText(text: String): BookMetadata? = withContext(Dispatchers.IO) {
        val isbn = extractIsbn(text)
        if (isbn != null) {
            return@withContext fetchFromIsbn(isbn)
        }
        val url = extractUrl(text)
        if (url == null) {
            val asin = extractAsin(text)
            if (asin != null) {
                return@withContext fetchFromAsin(asin)
            }
            return@withContext null
        }
        val asin = extractAmazonAsin(url)
        if (asin != null) {
            val openBd = fetchFromIsbn(asin)
            if (openBd != null) return@withContext openBd.copy(asin = asin)
        }
        fetchFromUrl(url, asin)
    }

    private fun fetchFromUrl(url: String, asin: String? = null): BookMetadata? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "YondaLog")
            .build()
        val response = client.newCall(request).execute()
        if (!response.isSuccessful) return null
        val html = response.body?.string() ?: return null
        val title = extractAmazonTitle(html)
            ?: extractMeta(html, "og:title")
            ?: extractMeta(html, "twitter:title")
            ?: extractTitleTag(html)
        val author = extractAmazonAuthor(html)
            ?: extractMeta(html, "author")
            ?: extractMeta(html, "og:author")
        val cover = extractMeta(html, "og:image")
        return BookMetadata(
            title = normalizeTitle(title),
            author = normalizeAuthor(author),
            publishedYear = extractPublishedYear(extractDatePublished(html)),
            isbn = null,
            asin = asin,
            coverUrl = cover?.trim().takeIf { !it.isNullOrBlank() }
        )
    }

    private fun normalizeIsbn(value: String): String? {
        val cleaned = value.replace("-", "").replace(" ", "")
        val raw = cleaned.filter { it.isDigit() || it == 'X' || it == 'x' }
        return when (raw.length) {
            10, 13 -> raw.uppercase()
            else -> null
        }
    }

    private fun extractIsbn(text: String): String? {
        val isbn13 = Regex("(?:97[89])\\d{10}").find(text)?.value
        if (isbn13 != null) return isbn13
        val isbn10 = Regex("\\b\\d{9}[\\dXx]\\b").find(text)?.value
        return isbn10
    }

    private fun extractAsin(text: String): String? {
        return Regex("\\b[A-Z0-9]{10}\\b", RegexOption.IGNORE_CASE)
            .find(text)
            ?.value
            ?.uppercase()
    }

    private fun normalizeAsin(value: String): String? {
        val cleaned = value.replace("-", "").replace(" ", "").uppercase()
        return if (Regex("^[A-Z0-9]{10}$").matches(cleaned)) cleaned else null
    }

    private fun extractAmazonAsin(url: String): String? {
        val patterns = listOf(
            Regex("/dp/([A-Z0-9]{10})", RegexOption.IGNORE_CASE),
            Regex("/gp/product/([A-Z0-9]{10})", RegexOption.IGNORE_CASE),
            Regex("/product/([A-Z0-9]{10})", RegexOption.IGNORE_CASE)
        )
        return patterns.firstNotNullOfOrNull { it.find(url)?.groupValues?.getOrNull(1) }?.uppercase()
    }

    private fun extractUrl(text: String): String? {
        return Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE).find(text)?.value
    }

    private fun extractMeta(html: String, key: String): String? {
        val pattern1 = Regex(
            "<meta[^>]+(?:property|name)=['\"]$key['\"][^>]+content=\"([^\"]+)\"",
            RegexOption.IGNORE_CASE
        )
        val pattern2 = Regex(
            "<meta[^>]+content=\"([^\"]+)\"[^>]+(?:property|name)=['\"]$key['\"]",
            RegexOption.IGNORE_CASE
        )
        return pattern1.find(html)?.groupValues?.getOrNull(1)
            ?: pattern2.find(html)?.groupValues?.getOrNull(1)
    }

    private fun extractTitleTag(html: String): String? {
        return Regex("<title>(.*?)</title>", RegexOption.IGNORE_CASE)
            .find(html)
            ?.groupValues
            ?.getOrNull(1)
    }

    private fun extractAmazonTitle(html: String): String? {
        val pattern = Regex("<span[^>]*id=\"productTitle\"[^>]*>(.*?)</span>", RegexOption.IGNORE_CASE)
        return pattern.find(html)?.groupValues?.getOrNull(1)?.replace(Regex("\\s+"), " ")?.trim()
    }

    private fun extractAmazonAuthor(html: String): String? {
        val patterns = listOf(
            Regex("contributorNameID[^>]*>([^<]+)<", RegexOption.IGNORE_CASE),
            Regex("author notFaded[^>]*>\\s*<a[^>]*>([^<]+)</a>", RegexOption.IGNORE_CASE),
            Regex("bylineInfo[^>]*>.*?by\\s+([^<]+)<", RegexOption.IGNORE_CASE),
            Regex("\"author\"\\s*:\\s*\\[\\s*\\{\\s*\"name\"\\s*:\\s*\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        )
        return patterns.firstNotNullOfOrNull { it.find(html)?.groupValues?.getOrNull(1) }?.trim()
    }

    private fun normalizeTitle(title: String?): String? {
        if (title.isNullOrBlank()) return null
        return title.split(" | ", " - ").firstOrNull()?.trim()
    }

    private fun normalizeAuthor(author: String?): String? {
        if (author.isNullOrBlank()) return null
        var text = author.trim()
        text = text.replace(Regex("[（(]\\s*\\d{4}[^)）]*[)）]"), "")
        text = text.replace(Regex("[,、]?\\s*\\d{4}\\s*[-~〜]\\s*\\d{0,4}(?=(\\s*[;|/／、]|$))"), "")
        text = text.replace(Regex("\\s{2,}"), " ").trim()
        text = text.trim(' ', ',', '、')
        return text.takeIf { it.isNotBlank() }
    }

    private fun extractPublishedYear(value: String?): Int? {
        if (value.isNullOrBlank()) return null
        return Regex("(19|20)\\d{2}")
            .find(value)
            ?.value
            ?.toIntOrNull()
    }

    private fun extractDatePublished(html: String): String? {
        return Regex("\"datePublished\"\\s*:\\s*\"([^\"]+)\"", RegexOption.IGNORE_CASE)
            .find(html)
            ?.groupValues
            ?.getOrNull(1)
            ?: extractMeta(html, "article:published_time")
            ?: extractMeta(html, "book:release_date")
    }

    private fun isbn10To13(isbn10: String): String {
        val base = "978${isbn10.dropLast(1)}"
        val sum = base.mapIndexed { index, c ->
            val digit = c.digitToInt()
            if (index % 2 == 0) digit else digit * 3
        }.sum()
        val check = (10 - (sum % 10)) % 10
        return "$base$check"
    }
}

@Serializable
data class OpenBdBook(
    val summary: OpenBdSummary? = null
)

@Serializable
data class OpenBdSummary(
    val title: String? = null,
    val author: String? = null,
    val isbn: String? = null,
    val pubdate: String? = null,
    val cover: String? = null
)

data class BookMetadata(
    val title: String?,
    val author: String?,
    val publishedYear: Int?,
    val isbn: String?,
    val asin: String?,
    val coverUrl: String?
)
