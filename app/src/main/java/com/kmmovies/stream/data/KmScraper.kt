package com.kmmovies.stream.data

import com.kmmovies.stream.util.Net
import org.json.JSONObject
import org.jsoup.nodes.Document

object KmScraper {

    private val SLUG_RE = Regex("""kmmovies\.guru/([^/?#]+)/?""")
    private val YEAR_RE = Regex("""\((\d{4})\)""")
    private val CLOUD_ID_RE = Regex("""kmcloud\.lol/s/([A-Za-z0-9]+)""")
    private val EP_RE = Regex("""(?i)(episode\s*\d{1,3}|^e\d{1,3}\b)""")
    private val KEEP = setOf("720p", "1080p")

    private fun slugOf(href: String): String? =
        SLUG_RE.find(href)?.groupValues?.get(1)
            ?: href.trimEnd('/').substringAfterLast('/').ifBlank { null }

    fun cards(html: String): List<Movie> {
        val doc = org.jsoup.Jsoup.parse(html)
        return doc.select("article.movie-card").mapNotNull { card ->
            val a = card.selectFirst("a[href]") ?: return@mapNotNull null
            val slug = slugOf(a.absUrl("href").ifEmpty { a.attr("href") }) ?: return@mapNotNull null
            val poster = card.selectFirst("img.poster")?.let { it.absUrl("src").ifEmpty { it.attr("src") } }
                ?: return@mapNotNull null
            val raw = card.selectFirst("h3.movie-title")?.text() ?: return@mapNotNull null
            val meta = card.select(".meta-row span").map { it.text() }
            Movie(
                slug = slug,
                title = raw.replace(YEAR_RE, "").trim(),
                year = YEAR_RE.find(raw)?.groupValues?.get(1).orEmpty(),
                poster = poster,
                badge = card.selectFirst(".badge-left")?.text().orEmpty(),
                rating = card.selectFirst(".badge")?.text()?.replace("â­", "")?.trim().orEmpty(),
                languages = card.selectFirst(".badge-audio")?.text().orEmpty(),
                isSeries = meta.any { it.equals("Series", true) },
            )
        }.distinctBy { it.slug }
    }

    private fun sourceOf(btn: org.jsoup.nodes.Element): Source? {
        val id = CLOUD_ID_RE.find(btn.absUrl("href").ifEmpty { btn.attr("href") })
            ?.groupValues?.get(1) ?: return null
        val label = btn.selectFirst(".dl-res")?.text()?.trim()?.lowercase() ?: return null
        val match = KEEP.firstOrNull { label.startsWith(it.take(3)) } ?: return null
        return Source(match, btn.selectFirst(".dl-size")?.text().orEmpty(), id)
    }

    private fun episodes(doc: Document): List<Episode> {
        val out = mutableListOf<Episode>()
        var current: String? = null
        doc.select("h2, h3, h4, h5, .ep-title, .episode-title, a.dl-btn").forEach { el ->
            if (el.tagName() == "a") {
                val src = sourceOf(el) ?: return@forEach
                val idx = current?.let { t -> out.indexOfFirst { it.title == t } } ?: -1
                if (idx >= 0) out[idx] = out[idx].copy(sources = out[idx].sources + src)
            } else if (EP_RE.containsMatchIn(el.text()) && el.text().length < 90) {
                current = el.text().trim()
                if (out.none { it.title == current }) out += Episode(current!!)
            }
        }
        return out.filter { it.sources.isNotEmpty() }
    }

    fun detail(html: String, slug: String): MovieDetail {
        val doc = org.jsoup.Jsoup.parse(html)
        val ld = doc.select("script[type=application/ld+json]")
            .mapNotNull { runCatching { JSONObject(it.data()) }.getOrNull() }
            .flatMap { root ->
                val g = root.optJSONArray("@graph") ?: return@flatMap emptyList<JSONObject>()
                (0 until g.length()).mapNotNull { g.optJSONObject(it) }
            }
            .firstOrNull { it.optString("@type") in listOf("Movie", "TVSeries") }

        val flat = doc.select("a.dl-btn").mapNotNull { sourceOf(it) }.distinctBy { it.label + it.size }

        return MovieDetail(
            slug = slug,
            title = ld?.optString("name")?.takeIf { it.isNotBlank() }
                ?: doc.selectFirst("h1.hero-title")?.text().orEmpty(),
            year = ld?.optString("datePublished")?.take(4).orEmpty(),
            poster = ld?.optString("image") ?: doc.selectFirst("img.hero-poster")?.attr("src").orEmpty(),
            overview = ld?.optString("description")
                ?: doc.selectFirst(".hero-description")?.text().orEmpty(),
            rating = ld?.optJSONObject("aggregateRating")?.optString("ratingValue")
                ?: doc.selectFirst(".rating-star")?.text()?.replace("â˜…", "")?.trim().orEmpty(),
            runtime = doc.select(".about-meta-box")
                .firstOrNull { it.text().startsWith("Runtime") }
                ?.selectFirst(".about-meta-value")?.text().orEmpty(),
            genres = (0 until (ld?.optJSONArray("genre")?.length() ?: 0))
                .mapNotNull { ld?.optJSONArray("genre")?.optString(it) },
            cast = doc.select(".about-cast-chip span:last-child").map { it.text() },
            sources = flat,
            episodes = episodes(doc),
        )
    }

    fun latest() = cards(Net.get(Net.SITE + "/"))
    fun trending() = cards(Net.get(Net.SITE + "/trending/"))
    fun category(slug: String) = cards(Net.get("${Net.SITE}/category/$slug/"))
    fun search(q: String) =
        cards(Net.get("${Net.SITE}/?s=" + java.net.URLEncoder.encode(q, "UTF-8")))

    fun detail(slug: String) = detail(Net.get("${Net.SITE}/$slug/"), slug)
}