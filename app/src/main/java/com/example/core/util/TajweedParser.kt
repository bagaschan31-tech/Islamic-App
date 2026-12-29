package com.example.core.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.core.model.TajweedRuleType
import com.example.core.model.TajweedSegment

/**
 * Deterministic parser for verified Tajwid markup returned by Quran.com API v4 (`uthmani_tajweed`)
 * and Al-Quran Cloud (`quran-tajweed`), plus safe HTML cleanup for Tafsir text.
 * NEVER fabricates or guesses Tajwid rules when markup is absent.
 */
object TajweedParser {

    private val quranComTagRegex = Regex(
        """<(tajweed|span)\s+class=["']?([a-zA-Z0-9_-]+)["']?[^>]*>(.*?)</\1>""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    // Matches Al-Quran Cloud bracket format e.g. [h:1[ٱ]] or [l[ل]] or [n[ـٰ]]
    private val alQuranCloudTokenRegex = Regex("""\[([a-zA-Z]+)(?::\d+)?\[([^\]]*)\]\]?""")

    private val htmlTagRegex = Regex("<[^>]+>")

    fun mapQuranComClassToRule(cssClass: String): TajweedRuleType? = when (cssClass.lowercase()) {
        "ghunnah" -> TajweedRuleType.GHUNNAH
        "idgham_ghunnah", "idgham_shafawi" -> TajweedRuleType.IDGHAM_GHUNNAH
        "idgham_wo_ghunnah", "idgham_mutajanisayn", "idgham_mutaqaribayn" -> TajweedRuleType.IDGHAM_NO_GHUNNAH
        "ikhafa", "ikhfa", "ikhafa_shafawi", "ikhfa_shafawi" -> TajweedRuleType.IKHFA
        "iqlab" -> TajweedRuleType.IQLAB
        "qalaqah", "qalqalah" -> TajweedRuleType.QALQALAH
        "madda_normal" -> TajweedRuleType.MAD_NORMAL
        "madda_permissible", "madda_obligatory", "madda_necessary" -> TajweedRuleType.MAD_LONG
        "ham_wasl", "laam_shamsiyah", "slnt", "silent" -> TajweedRuleType.HAMZAH_WASL_SILENT
        else -> null
    }

    fun mapAlQuranCloudCodeToRule(code: String): TajweedRuleType? = when (code.lowercase()) {
        "g" -> TajweedRuleType.GHUNNAH
        "a", "w" -> TajweedRuleType.IDGHAM_GHUNNAH
        "u", "d" -> TajweedRuleType.IDGHAM_NO_GHUNNAH
        "f", "c" -> TajweedRuleType.IKHFA
        "i" -> TajweedRuleType.IQLAB
        "q" -> TajweedRuleType.QALQALAH
        "n" -> TajweedRuleType.MAD_NORMAL
        "p", "o", "m" -> TajweedRuleType.MAD_LONG
        "h", "l", "s" -> TajweedRuleType.HAMZAH_WASL_SILENT
        else -> null
    }

    fun parseSegments(rawTaggedText: String): List<TajweedSegment> {
        val trimmed = rawTaggedText.trim()
        if (trimmed.isEmpty()) return emptyList()

        return if (trimmed.contains("<tajweed", ignoreCase = true) || trimmed.contains("<span", ignoreCase = true)) {
            parseQuranComHtml(trimmed)
        } else if (alQuranCloudTokenRegex.containsMatchIn(trimmed)) {
            parseAlQuranCloudBrackets(trimmed)
        } else {
            listOf(TajweedSegment(text = trimmed, rule = null))
        }
    }

    private fun parseQuranComHtml(input: String): List<TajweedSegment> {
        val segments = mutableListOf<TajweedSegment>()
        var cursor = 0
        for (match in quranComTagRegex.findAll(input)) {
            if (match.range.first > cursor) {
                val plain = stripAnyStrayHtml(input.substring(cursor, match.range.first))
                if (plain.isNotEmpty()) segments += TajweedSegment(plain, null)
            }
            val tagName = match.groupValues[1].lowercase()
            val cssClass = match.groupValues[2].lowercase()
            val innerText = stripAnyStrayHtml(match.groupValues[3])
            // Skip verse-end glyph marker (<span class=end>١</span>) because reader shows Ayah badge cleanly
            if (!(tagName == "span" && cssClass == "end") && innerText.isNotEmpty()) {
                val rule = mapQuranComClassToRule(cssClass)
                segments += TajweedSegment(innerText, rule)
            }
            cursor = match.range.last + 1
        }
        if (cursor < input.length) {
            val tail = stripAnyStrayHtml(input.substring(cursor))
            if (tail.isNotEmpty()) segments += TajweedSegment(tail, null)
        }
        return segments
    }

    private fun parseAlQuranCloudBrackets(input: String): List<TajweedSegment> {
        val segments = mutableListOf<TajweedSegment>()
        var cursor = 0
        for (match in alQuranCloudTokenRegex.findAll(input)) {
            if (match.range.first > cursor) {
                val plain = input.substring(cursor, match.range.first)
                if (plain.isNotEmpty()) segments += TajweedSegment(plain, null)
            }
            val code = match.groupValues[1]
            val innerText = match.groupValues[2]
            if (innerText.isNotEmpty()) {
                segments += TajweedSegment(innerText, mapAlQuranCloudCodeToRule(code))
            }
            cursor = match.range.last + 1
        }
        if (cursor < input.length) {
            val tail = input.substring(cursor)
            if (tail.isNotEmpty()) segments += TajweedSegment(tail, null)
        }
        return segments
    }

    fun buildColoredArabicString(
        rawTaggedText: String,
        isDarkTheme: Boolean,
        defaultTextColor: Color
    ): AnnotatedString {
        val segments = parseSegments(rawTaggedText)
        return buildAnnotatedString {
            segments.forEach { seg ->
                val color = seg.rule?.let { rule ->
                    Color(if (isDarkTheme) rule.darkColorHex else rule.lightColorHex)
                } ?: defaultTextColor
                withStyle(SpanStyle(color = color)) {
                    append(seg.text)
                }
            }
        }
    }

    fun extractPlainArabic(rawTaggedText: String): String {
        val segments = parseSegments(rawTaggedText)
        return segments.joinToString(separator = "") { it.text }.trim()
    }

    fun cleanLeadingBasmalahInTaggedText(
        surahNumber: Int,
        ayahNumber: Int,
        rawTaggedText: String
    ): String {
        val trimmed = rawTaggedText.trim()
        if (ayahNumber != 1 || surahNumber == 1 || surahNumber == 9) {
            return trimmed
        }
        // Only strip Basmalah prefix if the plain text starts with Bismillah and has remainder after Ar-Rahim
        val rahimEndMarker = "رَّح"
        val endIdx = trimmed.indexOf("</tajweed>مِ")
        if (trimmed.startsWith("بِسْمِ") && endIdx in 15..280) {
            val afterEnd = trimmed.indexOf("مِ", endIdx) + 2
            if (afterEnd in 16..trimmed.length) {
                val remainder = trimmed.substring(afterEnd).trim()
                if (remainder.isNotEmpty()) return remainder
            }
        }
        if (trimmed.startsWith("بِسْمِ") && trimmed.contains(rahimEndMarker)) {
            val plainIdx = trimmed.indexOf("ٱلرَّحِيمِ")
            if (plainIdx in 15..75) {
                val remainder = trimmed.substring(plainIdx + "ٱلرَّحِيمِ".length).trim()
                if (remainder.isNotEmpty()) return remainder
            }
        }
        return trimmed
    }

    fun formatTafsirPlainText(rawText: String): String {
        if (rawText.isBlank()) return ""
        return rawText
            .replace(Regex("</(h[1-6]|p|div|li|br\\s*/?)>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(htmlTagRegex, "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun stripAnyStrayHtml(text: String): String =
        text.replace(htmlTagRegex, "")
}
