package com.rhoaias.studio.domain.sites

import com.rhoaias.studio.domain.model.SiteEntry
import java.net.URI

/**
 * Importador estricto de sitios desde Markdown.
 * Solo acepta líneas que sean una URL cruda que empiece por https://
 * (se permiten viñetas "- " o "* " al inicio). Todo lo demás se rechaza.
 */
object MarkdownSites {

    data class Result(val accepted: List<SiteEntry>, val rejected: List<Pair<Int, String>>)

    private val bullet = Regex("""^\s*(?:[-*+]|\d+\.)\s+""")

    fun parse(text: String): Result {
        val ok = mutableListOf<SiteEntry>()
        val bad = mutableListOf<Pair<Int, String>>()
        text.lines().forEachIndexed { i, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val candidate = line.replace(bullet, "").trim()
            if (isValidHttps(candidate)) {
                ok.add(SiteEntry(name = nameFor(candidate), url = candidate))
            } else {
                bad.add(i + 1 to raw)
            }
        }
        return Result(ok.distinctBy { it.url }, bad)
    }

    fun isValidHttps(url: String): Boolean {
        if (!url.startsWith("https://") || url.any { it.isWhitespace() }) return false
        return try {
            val host = URI(url).host
            !host.isNullOrBlank() && host.contains('.')
        } catch (_: Exception) {
            false
        }
    }

    fun nameFor(url: String): String = try {
        URI(url).host.removePrefix("www.").substringBeforeLast('.').replaceFirstChar { it.uppercase() }
    } catch (_: Exception) {
        url
    }
}
