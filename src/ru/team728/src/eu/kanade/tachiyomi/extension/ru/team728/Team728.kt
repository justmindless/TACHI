package eu.kanade.tachiyomi.extension.ru.team728

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.ParsedHttpSource
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class Team728 : ParsedHttpSource() {
    override val name = "728 Team"
    override val baseUrl = "https://ab.728.team"
    override val lang = "ru"
    override val supportsLatest = false

    override fun popularMangaRequest(page: Int): Request =
        GET("$baseUrl/comic?page=$page", headers)

    override fun popularMangaSelector(): String =
        "a[href^=/comic/], .comic-item a, .book-item a, .manga-item a"

    override fun popularMangaNextPageSelector(): String =
        "a[rel=next], .pagination a.next, .pagination-next"

    override fun popularMangaFromElement(element: Element): SManga {
        val link = if (element.tagName() == "a") element else element.selectFirst("a[href]") ?: element
        val manga = SManga.create()
        manga.url = normalizeMangaUrl(link.attr("href"))
        manga.title = firstNonBlank(
            link.selectFirst("img")?.attr("alt"),
            link.selectFirst(".title, .name")?.text(),
            link.text(),
            manga.url.substringAfterLast("/")
        )
        val image = link.selectFirst("img")
        manga.thumbnail_url = absoluteUrl(firstNonBlank(
            image?.attr("data-src"),
            image?.attr("data-original"),
            image?.attr("src")
        ))
        return manga
    }

    override fun searchMangaRequest(page: Int, query: String, filters: FilterList): Request {
        val url = "$baseUrl/comic".toHttpUrl().newBuilder()
            .addQueryParameter("keyword", query)
            .addQueryParameter("page", page.toString())
            .build()
        return GET(url, headers)
    }

    override fun searchMangaSelector(): String = popularMangaSelector()
    override fun searchMangaFromElement(element: Element): SManga = popularMangaFromElement(element)
    override fun searchMangaNextPageSelector(): String = popularMangaNextPageSelector()

    override fun mangaDetailsParse(document: Document): SManga {
        val manga = SManga.create()
        manga.author = firstText(document, ".author, [class*=author]")
        manga.artist = firstText(document, ".artist, [class*=artist]")
        manga.description = firstText(document, ".description, .summary, .detail-content, [class*=description]")
        manga.genre = document.select(".genre a, .genres a, [class*=genre] a")
            .joinToString { it.text() }.ifBlank { null }
        manga.status = when {
            document.text().contains("Заверш", ignoreCase = true) -> SManga.COMPLETED
            document.text().contains("Продолжа", ignoreCase = true) -> SManga.ONGOING
            else -> SManga.UNKNOWN
        }
        manga.thumbnail_url = absoluteUrl(firstNonBlank(
            document.selectFirst(".cover img, .comic-cover img, .book-cover img")?.attr("src"),
            document.selectFirst("meta[property=og:image]")?.attr("content")
        ))
        return manga
    }

    override fun chapterListSelector(): String =
        "a[href*=/comic/], .chapter-list a, .chapters a, [class*=chapter] a"

    override fun chapterFromElement(element: Element): SChapter {
        val link = if (element.tagName() == "a") element else element.selectFirst("a[href]") ?: element
        return SChapter.create().apply {
            url = link.attr("href")
            name = firstNonBlank(link.text(), link.attr("title"), "Chapter")
        }
    }

    override fun pageListParse(document: Document): List<Page> {
        val imageUrls = document.select(
            ".reader img, .reading-content img, .chapter-content img, #chapter-content img, .page img, img[data-src], img[data-original]"
        ).mapNotNull { image ->
            firstNonBlank(
                image.attr("data-src"),
                image.attr("data-original"),
                image.attr("data-lazy-src"),
                image.attr("data-url"),
                image.attr("src")
            ).takeIf { it.isNotBlank() }
        }
        val linkedImageUrls = document.select(
            "a[href$=.jpg], a[href$=.jpeg], a[href$=.png], a[href$=.webp]"
        ).map { it.attr("href") }
        return (imageUrls + linkedImageUrls)
            .map(::absoluteUrl)
            .filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinct()
            .mapIndexed { index, url -> Page(index, imageUrl = url) }
    }

    override fun imageUrlParse(document: Document): String =
        firstNonBlank(
            document.selectFirst(".reader img, .reading-content img, .chapter-content img")?.absUrl("src"),
            document.selectFirst("meta[property=og:image]")?.attr("content")
        )

    override fun getMangaUrl(manga: SManga): String = baseUrl + manga.url
    override fun getChapterUrl(chapter: SChapter): String =
        if (chapter.url.startsWith("http")) chapter.url else baseUrl + chapter.url

    private fun normalizeMangaUrl(raw: String): String {
        val path = if (raw.startsWith("http")) raw.toHttpUrl().encodedPath else raw
        return path.substringBefore("?").trimEnd('/')
    }

    private fun absoluteUrl(raw: String): String = when {
        raw.isBlank() -> ""
        raw.startsWith("http://") || raw.startsWith("https://") -> raw
        raw.startsWith("//") -> "https:$raw"
        raw.startsWith("/") -> baseUrl + raw
        else -> "$baseUrl/$raw"
    }

    private fun firstText(document: Document, selector: String): String? =
        document.selectFirst(selector)?.text()?.takeIf { it.isNotBlank() }

    private fun firstNonBlank(vararg values: String?): String =
        values.firstOrNull { !it.isNullOrBlank() } ?: ""
}
