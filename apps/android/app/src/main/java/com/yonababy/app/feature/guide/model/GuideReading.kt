package com.yonababy.app.feature.guide.model

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr

sealed class GuideBlock {
    data class Heading(val level: Int, val text: String) : GuideBlock()
    data class Paragraph(val text: String) : GuideBlock()
    data class Bullets(val items: List<String>) : GuideBlock()
    data class Numbers(val items: List<String>) : GuideBlock()
    data class Callout(val text: String) : GuideBlock()
}

data class GuidePiece(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val url: String? = null,
)

private val calloutTitle get() = localized("loc_guidereading_bilmen_gerekenler")
private val numberLine = Regex("^\\d+[.)]\\s+(.*)$")
private val headingLine = Regex("^(#{1,6})\\s+(.*)$")

fun guidePublishedLabel(iso: String?): String? {
    val day = iso?.trim()?.take(10).orEmpty()
    if (!day.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return null
    val label = formatIsoDateTr(day)
    return if (label == day) null else label
}

fun guideHttpUrl(url: String?): String? {
    val raw = url?.trim().orEmpty()
    if (!raw.startsWith("https://") && !raw.startsWith("http://")) return null
    return raw
}

fun guidePageRange(start: Int, end: Int): IntRange? {
    if (start < 1 || end < start) return null
    return start..end
}

fun guideBlocks(title: String, body: String): List<GuideBlock> {
    val lines = guidePlain(body).replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<GuideBlock>()
    val paragraph = mutableListOf<String>()
    var index = 0

    fun flushParagraph() {
        val text = paragraph.joinToString(" ").trim()
        paragraph.clear()
        if (text.isNotEmpty() && !isGuideDisclaimer(text)) blocks.add(GuideBlock.Paragraph(text))
    }

    while (index < lines.size) {
        val line = lines[index].trim()
        val heading = headingLine.matchEntire(line)
        if (heading != null) {
            flushParagraph()
            val level = heading.groupValues[1].length.coerceAtMost(3)
            val text = heading.groupValues[2].trim()
            if (text.isEmpty()) {
                index += 1
                continue
            }
            if (sameGuideHeading(text, calloutTitle)) {
                val note = mutableListOf<String>()
                index += 1
                while (index < lines.size && headingLine.matchEntire(lines[index].trim()) == null) {
                    val part = lines[index].trim()
                    if (part.isNotEmpty() && !isGuideDisclaimer(part.removePrefix("> ").trim())) {
                        note.add(part.removePrefix("> ").removePrefix("- ").trim())
                    }
                    index += 1
                }
                val callout = note.filter { it.isNotEmpty() }.joinToString("\n")
                if (callout.isNotEmpty()) blocks.add(GuideBlock.Callout(callout))
                continue
            }
            blocks.add(GuideBlock.Heading(level, text))
            index += 1
            continue
        }
        if (line.startsWith("> ")) {
            flushParagraph()
            val note = mutableListOf<String>()
            while (index < lines.size && lines[index].trim().startsWith("> ")) {
                val part = lines[index].trim().removePrefix("> ").trim()
                if (part.isNotEmpty() && !isGuideDisclaimer(part)) note.add(part)
                index += 1
            }
            val callout = note.joinToString("\n")
            if (callout.isNotEmpty()) blocks.add(GuideBlock.Callout(callout))
            continue
        }
        if (line.startsWith("- ")) {
            flushParagraph()
            val items = mutableListOf<String>()
            while (index < lines.size) {
                val item = lines[index].trim()
                if (item.startsWith("- ")) {
                    val text = item.removePrefix("- ").trim()
                    if (text.isNotEmpty()) items.add(text)
                    index += 1
                } else if (item.isEmpty() && lines.getOrNull(index + 1)?.trim()?.startsWith("- ") == true) {
                    index += 1
                } else {
                    break
                }
            }
            if (items.isNotEmpty()) blocks.add(GuideBlock.Bullets(items))
            continue
        }
        if (numberLine.matches(line)) {
            flushParagraph()
            val items = mutableListOf<String>()
            while (index < lines.size) {
                val match = numberLine.matchEntire(lines[index].trim())
                if (match != null) {
                    val text = match.groupValues[1].trim()
                    if (text.isNotEmpty()) items.add(text)
                    index += 1
                } else if (lines[index].trim().isEmpty() && numberLine.matches(lines.getOrNull(index + 1)?.trim().orEmpty())) {
                    index += 1
                } else {
                    break
                }
            }
            if (items.isNotEmpty()) blocks.add(GuideBlock.Numbers(items))
            continue
        }
        if (line.isEmpty()) {
            flushParagraph()
        } else {
            paragraph.add(line)
        }
        index += 1
    }
    flushParagraph()
    val first = blocks.firstOrNull()
    if (first is GuideBlock.Heading && sameGuideHeading(first.text, title)) {
        blocks.removeAt(0)
    }
    return blocks
}

fun guidePieces(raw: String): List<GuidePiece> {
    val text = raw
    val pieces = mutableListOf<GuidePiece>()
    val buffer = StringBuilder()
    var index = 0

    fun flush() {
        if (buffer.isNotEmpty()) {
            pieces.add(GuidePiece(buffer.toString()))
            buffer.clear()
        }
    }

    while (index < text.length) {
        if (text.startsWith("**", index)) {
            val end = text.indexOf("**", index + 2)
            if (end > index + 2) {
                flush()
                pieces.add(GuidePiece(text.substring(index + 2, end), bold = true))
                index = end + 2
                continue
            }
        }
        if (text[index] == '[') {
            val labelEnd = text.indexOf("](", index + 1)
            val urlEnd = if (labelEnd > index) text.indexOf(')', labelEnd + 2) else -1
            if (labelEnd > index && urlEnd > labelEnd) {
                val label = text.substring(index + 1, labelEnd)
                val url = guideHttpUrl(text.substring(labelEnd + 2, urlEnd))
                if (label.isNotEmpty() && url != null) {
                    flush()
                    pieces.add(GuidePiece(label, url = url))
                    index = urlEnd + 1
                    continue
                }
            }
        }
        if (text[index] == '*' && !text.startsWith("**", index)) {
            val end = text.indexOf('*', index + 1)
            if (end > index + 1) {
                flush()
                pieces.add(GuidePiece(text.substring(index + 1, end), italic = true))
                index = end + 1
                continue
            }
        }
        buffer.append(text[index])
        index += 1
    }
    flush()
    return pieces
}

fun sameGuideHeading(left: String, right: String): Boolean {
    fun fold(value: String) = value.trim()
        .replace('–', '-')
        .replace('—', '-')
        .replace(Regex("\\s+"), " ")
    return fold(left) == fold(right)
}

fun isGuideDisclaimer(text: String): Boolean {
    val clean = text.trim()
    if (clean.length > 220) return false
    val folded = clean.lowercase()
    return folded.contains("genel bilgilendirme") && folded.contains("yerine geçmez")
}

fun guidePlain(raw: String): String {
    var text = raw.replace("\r\n", "\n")
    text = text.replace(Regex("(?i)<br\\s*/?>"), "\n")
    text = text.replace(Regex("(?i)</p>\\s*"), "\n\n")
    text = text.replace(Regex("(?i)<p[^>]*>"), "")
    text = text.replace(Regex("(?i)<h1[^>]*>"), "\n# ")
    text = text.replace(Regex("(?i)<h2[^>]*>"), "\n## ")
    text = text.replace(Regex("(?i)<h3[^>]*>"), "\n### ")
    text = text.replace(Regex("(?i)</h[1-6]>"), "\n")
    text = text.replace(Regex("(?i)<li[^>]*>"), "\n- ")
    text = text.replace(Regex("(?i)</li>"), "")
    text = text.replace(Regex("(?i)<strong>|<b>"), "**")
    text = text.replace(Regex("(?i)</strong>|</b>"), "**")
    text = text.replace(Regex("(?i)<em>|<i>"), "*")
    text = text.replace(Regex("(?i)</em>|</i>"), "*")
    text = text.replace(Regex("(?i)<a\\s+href=\"(https?://[^\"]+)\">([^<]*)</a>")) { match ->
        "[${match.groupValues[2]}](${match.groupValues[1]})"
    }
    text = text.replace(Regex("<[^>]+>"), "")
    return text
}
